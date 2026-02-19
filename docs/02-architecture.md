# 02. Architecture

## 서비스 구조
- 단일 서비스: Lakey
- 내부 모듈: `collector`, `refiner`, `brain`
- 저장 계층: `com.lakey.store`
  - `DomainEventService`
  - `gateway` (`DomainEventStore`, `AnalysisJobStore`)
  - `repository`
  - `entity` (`*Jpo`)

## 모듈 책임
- Collector
  - RawEvent ingest API 입력 검증
  - (`sourceSystem`, `eventId`) 유니크 기준 멱등 저장
  - RawEvent 저장 후 즉시 트랜잭션 종료
- Refiner
  - `NEW` RawEvent 폴링 조회
  - Converter(`supports(rawEvent)`) 라우팅으로 Timeline/Profile 변환
  - 결과에 따라 RawEvent 상태 갱신(`PROCESSED|FAILED|SKIPPED`)
- Brain
  - AnalysisJob 큐(FIFO) 실행
  - 대상(`subjectType`, `subjectIds`) 기반 분석 실행
  - 실행/이력/결과 저장 및 재시도 처리

## 주요 처리 흐름
- 1. Collector가 RawEvent 저장
- 2. Refiner 워커가 NEW RawEvent 폴링
- 3. Converter가 Timeline/Profile 생성
- 4. RawEvent 상태 갱신 (`PROCESSED|FAILED|SKIPPED`)
- 5. Brain이 AnalysisJob 실행
- 6. 결과/이력 저장

## 배포/분리 원칙
- v1은 단일 배포(모놀리스) 운영
- 모듈 간 내부 인터페이스를 유지해 향후 독립 서비스 분리 가능하도록 설계
- Collector 트랜잭션과 Refiner 트랜잭션은 분리

## RawEvent 상태 전이
- `NEW -> PROCESSED`
- `NEW -> FAILED`
- `NEW -> SKIPPED`
- 운영 재처리 시 수동 requeue를 통해 `NEW`로 복귀 가능

## AnalysisJob 실행 모델
- 실행 모드
  - `ONCE`: 1회 실행 후 종료
  - `PERIODIC`: 주기 실행, 성공 후 `PENDING` 복귀
- 제어 API
  - `POST /api/v1/analysis-jobs/{jobId}:pause`
  - `POST /api/v1/analysis-jobs/{jobId}:resume`
- 상태 전이
  - `PENDING -> RUNNING -> SUCCEEDED` (`ONCE`)
  - `PENDING -> RUNNING -> PENDING` (`PERIODIC`)
  - `PENDING <-> PAUSED` (`PERIODIC` only)
  - `RUNNING -> PENDING` (재시도 가능 실패)
  - `RUNNING -> FAILED` (재시도 소진)
- 스케줄링/큐
  - FIFO 우선순위
  - 기본 동시 실행 수: `1`

## 대상 기반 분석
- Job 등록 시 `subjectType`, `subjectIds` 지정
- `subjectIds`가 여러 개면 대상별로 분석 실행
- 대상별 프롬프트/결과를 생성하고 최종 결과를 병합 저장

## 도메인 모델 요약
- RawEvent
  - 원본 이벤트 append-only 저장
  - 주요 필드: `sourceSystem`, `eventId`, `occurredAt`, `eventType`, `payload`, `metadata`, `status`
  - 유니크 키: (`sourceSystem`, `eventId`)
- Timeline
  - 사건 이력 단위 레코드
  - 주요 필드: `subjectType`, `subjectId`, `category`, `occurredAt`, `description`, `sourceEventIds`
  - `description`은 한 줄 자연어 문장 사용
- Profile
  - 주체 최신 상태 스냅샷
  - 주요 필드: `subjectType`, `subjectId`, `category`, `occurredAt`, `content`, `sourceEventIds`
- AnalysisJob
  - 비동기 분석 요청 단위
  - 주요 필드: `analysisType`, `goal`, `subjectType`, `subjectIds`, `executionMode`, `intervalSeconds`, `status`
- AnalysisJobExecution / AnalysisHistory / AnalysisResult
  - 실행 시도, 단계별 이력, 결과 저장 모델
  - `AnalysisHistory`와 `AnalysisResult`는 1:1 페어
- TimelineSummary
  - Timeline 구간을 사실 기반 문장으로 요약한 레코드
  - 주요 필드: `subjectType`, `subjectId`, `category`, `periodType`, `summarizedFrom`, `summarizedTo`, `description`, `version`
  - 추적 필드: `registeredOn`, `modifiedOn` (전 엔티티 공통)
  - 유니크 키: (`subjectType`, `subjectId`, `category`, `periodType`, `summarizedFrom`, `summarizedTo`)
- TimelineSummaryJob
  - TimelineSummary 생성 정책 단위(스케줄/윈도우)
  - 주요 필드: `subjectType`, `subjectId`, `category`, `periodType`, `schedule`, `status`
  - 정책 필드 수정은 지원하지 않고, 변경 시 신규 Job 생성 + 기존 Job 비활성화
  - 유니크 제약(권장): 동일 대상의 `ACTIVE` Job 1개 (`subjectType`, `subjectId`, `category`, `periodType`, `status=ACTIVE`)

## TimelineSummary 생성 모델
- TimelineSummaryJob 등록 후 ACTIVE 상태인 Job을 워커가 주기적으로 스캔
- 워커가 이전 완료 구간(직전 주/직전 월)의 Timeline 조회 -> Summary 텍스트 생성 -> TimelineSummary upsert
- Task 키(권장): `subjectType + subjectId + category + periodType + summarizedFrom + summarizedTo`
- 기간 경계는 반열림 사용: `start <= occurredAt < end`
- 주간/월간 경계
  - WEEKLY: 월요일 00:00 ~ 다음 월요일 00:00
  - MONTHLY: 해당 월 1일 00:00 ~ 다음 달 1일 00:00

## TimelineSummaryJob 변경 정책
- Job 정책 변경은 in-place update 대신 교체 방식 사용
- 신규 Job 등록 시 분기
  - 동일 키(`subjectType`, `subjectId`, `category`, `periodType`)면 버전 업(`v2`)으로 처리
  - 키가 다르면 별개 Job으로 독립 운영
- 버전 업(`v2`) 처리 규칙
  - 1. 기존 `v1` 상태를 `INACTIVE`로 전환
  - 2. `v1` 미처리 Task는 `CANCEL` 고정
  - 3. 기존 TimelineSummary 처리 정책 선택 (`REPLACE` 또는 `KEEP`)
  - 4. `v2` Task 실행 시작
- 별개 Job은 기존 Job과 상호 영향 없이 병행 가능
- 상세 핸드오프 참고: `docs/07-timeline-summary-handoff.md`

## AnalysisJob 컨텍스트 조립 (Summary + Timeline)
- 목표: Summary 우선 활용, 미커버 구간만 raw Timeline 보강
- 조회 절차(권장)
  - 1. 범위 전체에 대해 TimelineSummary 메타 조회 (`id`, `periodType`, `summarizedFrom`, `summarizedTo`)
  - 2. 애플리케이션 로직에서 `MONTHLY -> WEEKLY` 순으로 커버리지 구성
  - 3. 선택된 Summary `id` 목록으로 본문(description) 조회
  - 4. 남은 gap 구간만 raw Timeline 조회
- 이 방식으로 월/주 혼재 상태에서도 중복 없이 컨텍스트 구성 가능

## AnalysisJob LLM Reranker 설계
- 목적
  - 질의와 무관한 TimelineSummary/Timeline 노이즈를 줄이고, 관련도가 높은 컨텍스트만 선별
- 처리 흐름
  - 1. `subjectType/subjectId + 기간` 기준으로 후보 데이터 수집
  - 2. 후보별 컨텍스트를 대상으로 LLM 평가 수행 (`overallScore`, `opinion`)
  - 3. 후보별 중간 결과 저장
  - 4. 점수 기반 Top N 집계 및 최종 의견 생성
- rerank 적용 여부
  - `AnalysisJob.analysisType` 정책으로 결정
  - `requiresCandidateRanking=true`인 타입만 후보 평가/랭킹 파이프라인 실행
- 저장 모델
  - `AnalysisCandidateAssessment`
  - 기본 필드: `jobId`, `candidateType`, `candidateId`, `overallScore`, `opinion`, `status`, `registeredOn`, `modifiedOn`
- 집계 모델
  - 후보별 `overallScore`를 기준으로 정렬해 Top N 추출
  - Top N 결과와 최종 의견은 Job 결과 도메인(`AnalysisResult` 계열)에 저장
- 중간 단계 도메인 확장 원칙
  - 중간 단계 유형이 많지 않다는 가정하에, 명시적 도메인 클래스로 분리
  - 예:
    - `AnalysisCandidateAssessment` (후보 평가/랭킹)
    - `AnalysisSubqueryResult` (질의 분해 후 세부 질의 결과, 필요 시)
  - 완전 schemaless payload 단일 도메인보다 명시적 필드 중심 설계를 우선
- 운영 규칙
  - Reranker 입력 후보 수, 상위 K는 정책으로 제한
  - 실패 시 최신순/기간순 fallback
  - 중간 단계 결과와 최종 집계 결과를 분리 저장

## Converter 라우팅 원칙
- Converter는 시스템 단위 고정 매핑이 아니라 `supports(rawEvent)`로 담당 여부를 판단
- 하나의 RawEvent에서 0..N Timeline/Profile 생성 가능
- 어떤 Converter도 처리하지 않으면 `SKIPPED` 처리
- 신규 분석 모델 추가 시 과거 RawEvent 재처리(requeue) 가능

## API 요약 (현재 구현)
- `POST /api/v1/raw-events:ingest`
- `POST /api/v1/raw-events:requeue`
- `GET /api/v1/raw-events:stats`
- `POST /api/v1/analysis-jobs`
- `GET /api/v1/analysis-jobs/{jobId}`
- `POST /api/v1/analysis-jobs/{jobId}:pause`
- `POST /api/v1/analysis-jobs/{jobId}:resume`
- `POST /api/v1/timeline-summary-jobs`
- `GET /api/v1/timeline-summary-jobs`
- `GET /api/v1/timeline-summary-jobs/{jobId}`
- `POST /api/v1/timeline-summary-jobs/{jobId}:pause`
- `POST /api/v1/timeline-summary-jobs/{jobId}:resume`
- `POST /api/v1/timeline-summary-jobs/{jobId}:run-once`
- `GET /api/v1/debug/raw-events`
- `GET /api/v1/debug/timelines`
- `GET /api/v1/debug/profiles`
- `GET /api/v1/debug/timeline-summaries`
- `POST /api/v1/debug/refiner:run-once`

## 빠른 검증 시나리오
- 1. `POST /api/v1/raw-events:ingest`로 RawEvent 적재
- 2. `POST /api/v1/debug/refiner:run-once` 실행
- 3. `GET /api/v1/debug/timelines`로 변환 결과 확인
- 4. `GET /api/v1/debug/profiles`로 최신 상태 결과 확인

## 트랜잭션 경계
- Collector 저장 트랜잭션과 Refiner 변환 트랜잭션 분리
- Refiner 실패가 RawEvent 저장 성공을 롤백하지 않음

## 현재/후속
- 현재: HTTP 수집 + 폴링 처리
- 후속: Kafka/Verifier(n8n) 연동
