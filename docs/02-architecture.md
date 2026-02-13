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
- `GET /api/v1/debug/raw-events`
- `GET /api/v1/debug/timelines`
- `GET /api/v1/debug/profiles`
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
