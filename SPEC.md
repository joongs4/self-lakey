# Lakey 기술 명세서

## 1. 목적
Lakey는 파편화된 업무 시스템 이벤트를 의사결정 가능한 정성 인사이트로 변환하는 이벤트 인사이트 플랫폼입니다.  
이 문서는 v1 도메인 모델, API 초안, 구현 단계를 정의합니다.

## 2. 범위
### 2.1 포함 범위 (v1)
- Kafka를 통해 업무 시스템의 도메인 이벤트를 수집합니다.
- 변경 불가능한 원본 이벤트를 저장합니다.
- 원본 이벤트를 타임라인/프로필 데이터로 정제합니다.
- 정제된 타임라인/프로필과 LLM을 사용해 비동기 분석 작업을 실행합니다.
- 검증 워커를 통해 생성된 리포트를 검증합니다.
- HTTP API로 작업/리포트 상태와 결과를 제공합니다.
- Kafka로 작업 생명주기 알림을 발행합니다.
- 1차 연동 도메인은 `DevLime` 이벤트 분석으로 정의합니다.
- 이후 타 업무 시스템 연동을 위해 커넥터/매핑 규칙 기반 확장 구조를 유지합니다.
- Lakey는 UI를 포함하지 않는 백엔드 기능 서비스(API + 이벤트 처리)로 한정합니다.

### 2.2 제외 범위 (v1)
- 실시간 스트리밍 대시보드
- 다중 LLM 라우팅 또는 모델 중재
- Human-in-the-loop 편집 UI
- 완전한 RBAC 정책 엔진 (기본 서비스 레벨 인증만 포함)
- 멀티테넌트 격리 (v1은 단일 테넌트)
- Lakey 자체 웹/모바일 UI 개발

## 3. 시스템 컨텍스트
### 3.1 구성 요소
- `Business Systems`: 소스 이벤트 생산자이자 결과 소비자
- `Kafka`: 수집, 검증, 완료 알림용 이벤트 버스
- `Collector`: 소스 이벤트를 소비하여 `RawEvent` 저장
- `Refiner`: `RawEvent`를 `Timeline`/`Profile`로 변환
- `Brain`: 작업 오케스트레이션, 리포트 생성, 재시도 로직 담당
- `Verifier`: 리포트 초안의 품질/정책 준수 검증 후 PASS/FAIL 반환
- `Verifier (n8n)`: 별도 배포된 n8n 워커, Kafka 인터페이스로만 Lakey와 통신
- `LLM Provider`: 요약, 임베딩, 생성 담당

### 3.2 상위 처리 흐름
1. 업무 시스템이 Kafka에 도메인 이벤트를 발행합니다.
2. Collector가 변경 불가능한 RawEvent를 저장하고 트랜잭션을 종료합니다.
3. Refiner는 Collector와 분리된 비동기 경로로 RawEvent를 소비/조회합니다.
4. Refiner가 RawEvent를 타임라인/프로필 데이터로 변환하고 저장합니다.
5. Refiner가 RawEvent 상태를 `PROCESSED` 또는 `FAILED`로 갱신합니다.
6. Brain이 분석 작업 요청을 받아 타임라인/프로필을 로드하고 초안 리포트를 생성합니다.
7. Brain이 검증 요청을 발행합니다.
8. Verifier가 검증 결과를 발행합니다.
9. Brain이 정책에 따라 리포트를 최종 확정하거나 재생성합니다.
10. Brain이 완료 이벤트를 발행합니다.

### 3.3 배포/모듈 구조 원칙 (v1)
- v1은 `Lakey` 단일 서비스(단일 배포 단위)로 운영합니다.
- 단일 서비스 내부를 `collector`, `refiner`, `brain` 모듈로 분리해 구현합니다.
- 모듈 간 호출은 명확한 내부 인터페이스로 제한하여, 추후 독립 서비스로 분리 가능하게 유지합니다.
- `Verifier(n8n)`만 외부 서비스로 분리 유지하며 Kafka로 통신합니다.

### 3.4 v1 기준 도메인 대상 (DevLime)
- PM 관점에서 팀원 단위 업무/근태 상태 및 평가를 제공합니다.
- 스크럼팀 단위로 Daily Scrum 점검 요약을 제공합니다.
- 분석 모델(초기):
  - `Member`: `Attendance`, `Work`, `Profile`
  - `ScrumTeam`: `Sprint`, `Attendance`, `Profile`

## 4. 도메인 모델
### 4.1 핵심 엔티티

#### `RawEvent`
- 설명: 수신한 원본 이벤트를 변경 없이 보관하는 엔티티
- 필드:
  - `sourceSystem` (string) - 커넥터/원천 시스템 식별자
  - `eventId` (string) - 원천 시스템 이벤트 ID
  - `eventType` (string) - 원천 시스템 이벤트 타입
  - `occurredAt` (timestamp) - 원천 시스템에서 이벤트가 발생한 시각
  - `payload` (jsonb) - 도메인 본문 전체 (키/구조 비고정)
  - `metadata` (jsonb, nullable) - 수집 부가정보(예: schema_version, headers)
  - `ingested_at` (timestamp) - Lakey 수집 시각
  - `status` (enum: `NEW|PROCESSED|FAILED`)
  - 유니크 키: (`sourceSystem`, `eventId`)

#### `Timeline` (v1 권장 표준 형태)
- 설명: `RawEvent`를 정제해 생성한 Timeline 단위 레코드
- 필드:
  - `timeline_id` (string, unique)
  - `subject_type` (string, 예: `Member`, `ScrumTeam`) - 시스템별 설정으로 확장 가능
  - `subject_id` (string) - 주체 ID (예: 팀원 ID, 스크럼팀 ID)
  - `category` (string, 예: `Attendance`, `Work`, `Profile`, `Sprint`) - 시스템별 설정으로 확장 가능
  - `occurredAt` (timestamp)
  - `description` (text) - 분석 입력용 한 줄 자연어 문장 (시각 정보는 중복 기입하지 않음)
  - `related_entity_type` (string, nullable, 예: `BacklogItem|Sprint|ActionItem|DailyScrum`)
  - `related_entity_id` (string, nullable)
  - `sourceSystem` (string)
  - `sourceEventIds` (array<string>)

#### `Profile` (v1 권장 표준 형태)
- 설명: 최신 상태 기반 분석을 위해 유지하는 주체 단위 스냅샷 레코드
- 필드:
  - `profile_id` (string, unique)
  - `subject_type` (string, 예: `Place`, `Member`, `ScrumTeam`) - 시스템별 설정으로 확장 가능
  - `subject_id` (string)
  - `category` (string, 예: `Profile`, `Usage`, `Access`) - 시스템별 설정으로 확장 가능
  - `occurredAt` (timestamp)
  - `content` (jsonb or text)
  - `sourceSystem` (string)
  - `sourceEventIds` (array<string>)
  - `updated_at` (timestamp)

#### `VectorIndexItem` (선택 사항, v1 권장)
- 설명: 검색(retrieval)용 임베딩 인덱스 행
- 필드:
  - `vector_id` (string, unique)
  - `subject_type` (string)
  - `subject_id` (string)
  - `target_type` (enum: `TIMELINE|PROFILE`)
  - `target_id` (string) - `timeline_id` 또는 `profile_id`
  - `dimension` (int)
  - `embedding` (vector)
  - `metadata` (jsonb)
  - `updated_at` (timestamp)

#### `AnalysisJob`
- 설명: 비동기 분석 요청 및 생명주기 상태
- 필드:
  - `job_id` (string, unique)
  - `requested_by` (string)
  - `goal` (string)
  - `input_scope` (jsonb) - 기간/엔티티 필터/템플릿
  - `schedule` (cron string, nullable)
  - `status` (enum: `PENDING|RUNNING|SUCCEEDED|FAILED`)
  - `retry_count` (int)
  - `max_retries` (int)
  - `created_at` (timestamp)
  - `updated_at` (timestamp)

#### `AnalysisJobExecution`
- 설명: AnalysisJob의 단일 실행 시도(Attempt)
- 필드:
  - `execution_id` (string, unique)
  - `job_id` (string, fk)
  - `attempt_no` (int)
  - `status` (enum: `RUNNING|SUCCEEDED|FAILED`)
  - `started_at` (timestamp)
  - `finished_at` (timestamp, nullable)
  - `created_at` (timestamp)
  - `updated_at` (timestamp)

#### `AnalysisHistory`
- 설명: 실행 중 발생한 단계별 이력(로그/진행 기록)
- 필드:
  - `history_id` (string, unique)
  - `execution_id` (string, fk)
  - `seq_no` (int)
  - `stage` (string)
  - `message` (string)
  - `created_at` (timestamp)

#### `AnalysisResult` (Abstract)
- 설명: AnalysisHistory와 1:1로 페어링되는 분석 결과 추상 타입
- 필드:
  - `result_id` (string, unique)
  - `execution_id` (string, fk)
  - `history_id` (string, unique fk)
  - `result_type` (enum: `REPORT|TEXT|JSON`)
  - `created_at` (timestamp)
- 하위 타입:
  - `AnalysisResultReport` (`title`, `body`)
  - `AnalysisResultText` (`text`)
  - `AnalysisResultJson` (`json`)

#### `AnalysisVerification` (선택)
- 설명: AnalysisHistory에 대한 검증 결과 (Verifier 연동 시 사용)
- 필드:
  - `verification_id` (string, unique)
  - `history_id` (string, unique fk)
  - `decision` (enum: `PASS|FAIL`)
  - `reason` (string)
  - `verified_at` (timestamp)

### 4.2 상태 전이
`AnalysisJob`:
- `PENDING -> RUNNING -> SUCCEEDED`
- `RUNNING -> PENDING` (실행 실패 + 재시도 가능)
- `RUNNING -> FAILED` (재시도 소진 또는 치명적 오류)

### 4.3 DevLime 샘플 JSON (v1)
#### RawEvent 입력 예시 (`DailyScrumCompleted`)
```json
{
  "sourceSystem": "devlime",
  "eventId": "evt_20250113_0001",
  "eventType": "DailyScrumCompleted",
  "occurredAt": "2025-01-13T09:15:00+09:00",
  "payload": {
    "teamId": "AB_DEV_001",
    "hostMemberId": "YH_1",
    "attendees": ["YH_1", "CS_1", "MH_1"],
    "summary": "민희 발사체 엔진 작업 딜레이, 마감기한 조정 필요",
    "risks": ["발사체 엔진 일정 지연"]
  },
  "metadata": {
    "schema_version": "1.0",
    "connector_version": "devlime-connector-0.1.0"
  },
  "ingested_at": "2025-01-13T00:15:02Z",
  "status": "NEW"
}
```

#### Timeline 출력 예시 (`RawEvent -> Timeline`)
```json
{
  "timeline_id": "tl_20250113_1001",
  "subject_type": "ScrumTeam",
  "subject_id": "AB_DEV_001",
  "category": "Sprint",
  "occurredAt": "2025-01-13T09:15:00+09:00",
  "description": "Daily Scrum에서 발사체 엔진 일정 지연이 보고되었고 마감 조정이 필요하다고 공유되었습니다.",
  "related_entity_type": "DailyScrum",
  "related_entity_id": "ds_20250113_AB_DEV_001",
  "sourceSystem": "devlime",
  "sourceEventIds": ["evt_20250113_0001"]
}
```

#### Profile 출력 예시 (`RawEvent -> Profile`)
```json
{
  "profile_id": "pf_member_CS_1",
  "subject_type": "Member",
  "subject_id": "CS_1",
  "category": "Attendance",
  "occurredAt": "2025-01-13T09:00:00+09:00",
  "content": {
    "attendanceStatus": "VACATION",
    "effectiveDate": "2025-01-13",
    "note": "연차 사용"
  },
  "sourceSystem": "devlime",
  "sourceEventIds": ["evt_20250113_0002"],
  "updated_at": "2025-01-13T00:00:02Z"
}
```

## 5. 데이터 및 저장소
### 5.1 논리 저장소
- `RawEvent Store` (`occurredAt` 기준 파티셔닝 가능한 append-only 저장소)
- `Timeline Store` (`subject_type`, `subject_id`, `category`, 기간 기준 조회 지원)
- `Profile Store` (`subject_type`, `subject_id`, `category` 최신 스냅샷 조회 지원)
- `Analysis Store` (`analysis_job`/`analysis_job_execution`/`analysis_history`/`analysis_result`/`analysis_verification` 정규화 테이블)
- `Vector Store` (검색 증강 분석 사용 시)

### 5.2 멱등성 및 순서 보장
- Collector는 (`sourceSystem`, `eventId`) 기준 중복 제거를 수행해야 합니다.
- Refiner는 재처리 시에도 멱등하게 동작해야 합니다.
- Collector와 Refiner는 서로 다른 트랜잭션 경계에서 동작해야 합니다.
- Refiner 처리 실패는 RawEvent 저장 트랜잭션에 영향을 주지 않아야 합니다.
- Job 실행기는 `job_id`당 단일 활성 실행을 보장해야 합니다.
- Job 스케줄러는 FIFO(요청 순서)로 작업을 가져와 실행해야 합니다.
- v1 기본 동시 실행 수(`max_concurrency`)는 `1`입니다.

## 6. 이벤트 계약 (Kafka 초안)
### 6.1 토픽
- `domain-events.raw` - 소스 도메인 이벤트
- `analysis.verify.request` - Brain -> Verifier
- `analysis.verify.result` - Verifier -> Brain
- `analysis.job.completed` - Brain -> downstream systems

### 6.2 메시지 형식
#### Verify Request
```json
{
  "jobId": "job_1001",
  "reportId": "rep_2001",
  "draftVersion": 2,
  "requestedAt": "2026-02-13T10:00:00Z",
  "checks": ["factuality", "policy", "format"]
}
```

#### Verify Result
```json
{
  "jobId": "job_1001",
  "reportId": "rep_2001",
  "decision": "FAIL",
  "reasons": ["missing citation for opening-hours claim"],
  "evaluatedAt": "2026-02-13T10:00:12Z"
}
```

#### Job Completed
```json
{
  "jobId": "job_1001",
  "status": "SUCCEEDED",
  "reportId": "rep_2003",
  "completedAt": "2026-02-13T10:01:00Z"
}
```

## 7. API 초안 (HTTP)
기본 경로: `/api/v1`

### 7.1 Jobs
#### `POST /analysis-jobs`
- 목적: 비동기 분석 작업 생성
- 요청:
```json
{
  "goal": "Generate weekly attendance risk summary",
  "inputScope": {
    "entityKeys": ["employee:hong"],
    "timeRange": {"from": "2026-02-01", "to": "2026-02-07"}
  },
  "schedule": null,
  "maxRetries": 2
}
```
- 응답: `202 Accepted`
```json
{
  "jobId": "job_1001",
  "status": "PENDING"
}
```

#### `GET /analysis-jobs/{jobId}`
- 목적: 작업 생명주기 상태 조회
- 응답: `200 OK`
```json
{
  "jobId": "job_1001",
  "status": "VERIFYING",
  "retryCount": 1,
  "updatedAt": "2026-02-13T10:00:15Z"
}
```

#### `POST /analysis-jobs/{jobId}:cancel`
- 목적: 대기 중 작업 취소
- 응답: `200 OK`

### 7.2 Reports
#### `GET /analysis-jobs/{jobId}/report`
- 목적: 작업의 최종 리포트 조회
- 응답:
  - `200 OK` 최종 확정된 경우
  - `409 Conflict` 아직 확정 전인 경우
  - `404 Not Found` 작업/리포트가 없는 경우
```json
{
  "reportId": "rep_2003",
  "jobId": "job_1001",
  "verificationStatus": "PASS",
  "body": {
    "title": "Weekly Attendance Risk Summary",
    "sections": []
  },
  "finalizedAt": "2026-02-13T10:01:00Z"
}
```

### 7.3 운영
#### `GET /health`
- Liveness/Readiness 프로브

#### `GET /metrics`
- Prometheus 메트릭 엔드포인트

## 8. 처리 규칙
### 8.1 정제
- 타임스탬프를 UTC로 정규화합니다.
- 소스별 이벤트 스키마를 표준 이벤트 엔벨로프로 매핑합니다.
- 규칙/템플릿 기반으로 `Timeline` 또는 `Profile`을 생성합니다.
- Timeline은 분석 친화성을 위해 이벤트를 한 줄 자연어(`description`)으로 변환해 저장합니다.
- `description`은 `occurredAt`과 중복되는 날짜/시각 표현을 포함하지 않는 간결 문장을 기본 규칙으로 합니다.
- 추적성을 위해 원천 이벤트 계보(`sourceEventIds`)를 저장합니다.
- RawEvent의 `payload`는 비정형 입력으로 간주하며, 도메인 키 구조를 사전에 고정하지 않습니다.
- Profile은 전체 스냅샷 입력을 기본으로 처리합니다.
- Atlas 계열 Profile 갱신은 `Upsert`를 기본 정책으로 하며, 필요 시 `Delete + Insert`를 대체 전략으로 허용합니다.
- 부분 필드 패치(Partial Update)는 v1 범위에서 제외합니다.
- Refiner 입력 경로는 두 가지를 허용합니다:
  - Kafka consume 방식
  - RawEvent `NEW` 상태 폴링 방식

### 8.2 변환 매핑 전략
- v1에서는 변환기(Converter) 코드에 이벤트 타입별 매핑 규칙을 하드코딩합니다.
  - 라우팅 방식: 각 Converter가 `supports(rawEvent)`로 처리 가능 여부를 판별
  - 하나의 RawEvent에 대해 2개 이상 Converter가 동시에 매칭되어 실행될 수 있음
  - 예: `eventType=A`일 때 `payload.someKey`를 `Timeline.subject_id`로 매핑
- 후속 버전에서는 메타 설정 기반 매핑으로 전환합니다.
  - 매핑 테이블 예: `eventType -> target_model(Timeline/Profile) -> field_mapping`
  - 운영 중 규칙 추가/수정 시 코드 배포 없이 설정 변경으로 반영하는 것을 목표로 합니다.

#### 8.2.1 DevLime v1 이벤트 매핑 표
| eventType | target | subjectType | subjectId 매핑 | category | description 생성 규칙 |
|---|---|---|---|---|---|
| `SprintCreated` | Timeline | `ScrumTeam` | `payload.teamId` | `Sprint` | `Sprint {payload.sprintId}가 등록되었습니다. 목표: {payload.goal}` |
| `SprintStatusChanged` | Timeline | `ScrumTeam` | `payload.teamId` | `Sprint` | `Sprint {payload.sprintId} 상태가 {payload.toStatus}로 변경되었습니다.` |
| `BacklogItemAssigned` | Timeline | `ScrumTeam` | `payload.teamId` | `Work` | `Backlog {payload.backlogItemId}가 Sprint {payload.sprintId}에 배정되었습니다.` |
| `BacklogItemStatusChanged` | Timeline | `Member` | `payload.assigneeId` | `Work` | `담당 작업 {payload.backlogItemId} 상태가 {payload.toStatus}로 변경되었습니다.` |
| `BacklogItemCompleted` | Timeline | `Member` | `payload.assigneeId` | `Work` | `담당 작업 {payload.backlogItemId}가 완료되었습니다.` |
| `DailyScrumCompleted` | Timeline | `ScrumTeam` | `payload.teamId` | `Sprint` | `{payload.summary}` |
| `AttendanceMarked` | Timeline | `Member` | `payload.memberId` | `Attendance` | `근태 상태가 {payload.attendanceStatus}로 기록되었습니다.` |
| `AttendanceMarked` | Profile | `Member` | `payload.memberId` | `Attendance` | `content.attendanceStatus={payload.attendanceStatus}, content.effectiveDate={payload.effectiveDate}` |

#### 8.2.2 v1 변환 규칙 제약
- `description`은 반드시 한 줄 문장으로 생성합니다.
- `description`에는 날짜/시각 문자열을 직접 넣지 않고, 시각은 `occurredAt`으로만 표현합니다.
- `subjectId` 매핑 경로가 비어 있으면 해당 이벤트는 `FAILED`로 마킹하고 사유를 로그에 남깁니다.
- 하나의 RawEvent가 Timeline과 Profile 둘 다 생성할 수 있습니다.
- 대상 converter가 없으면 RawEvent를 `SKIPPED`로 마킹합니다.
- 분석 모델 확장 시 기존 RawEvent를 재조회하여 재변환(reprocess)할 수 있어야 합니다.

### 8.3 생성 및 검증
- Brain은 Timeline/Profile(+ 선택적 검색)를 기반으로 리포트 초안을 생성합니다.
- 모든 초안은 최종 확정 전에 Verifier를 반드시 통과해야 합니다.
- FAIL이면 `max_retries` 소진 전까지 재생성합니다.
- 감사 가능성을 위해 모든 초안 버전을 저장합니다.

### 8.4 DevLime 분석 규칙 (v1)
- `Member` 관점 분석:
  - 업무 진행 상태, 지연/미해결 이슈, 근태 이상(휴가/지각/결근 등)을 통합 요약합니다.
  - 평가/리스크 코멘트는 Timeline 근거 이벤트를 기반으로 생성합니다.
- `ScrumTeam` 관점 Daily Scrum 점검:
  - 최근 조회 범위는 고정값 없이 분석 요청/정책 설정에 따라 결정합니다.
  - 미해결 이슈 진행 현황, 인력 공백 영향, 일정 리스크를 요약합니다.
  - 결과는 \"오늘 확인할 점\", \"리스크\", \"권장 액션\" 포맷으로 제공합니다.

## 9. 비기능 요구사항
- 가용성: API + 작업 오케스트레이션 월간 99.5%
- 내구성: RawEvent는 운영 보관 구간 내에서 수정/삭제하지 않음
- 지연 시간:
  - `POST /analysis-jobs` p95 < 300ms (enqueue only)
  - 리포트 생성 SLA는 설정 가능 (기본값: 작업당 5분 이내)
- 관측성:
  - Kafka, API, LLM 호출 전 구간 Correlation ID 추적
  - 구조화 로그 + 작업 단위 추적 + 재시도 카운터
- 보안:
  - 서비스 간 인증 (mTLS 또는 서명 토큰)
  - 전송/저장 구간 암호화
  - 필요 시 LLM 프롬프트 전 PII 최소화 및 마스킹

## 10. 구현 단계
### Phase 1: 기반 구축 (수집 + 저장)
- 산출물:
  - 단일 Lakey 애플리케이션 골격 + 내부 모듈 패키지(`collector/refiner/brain`) 구성
  - `domain-events.raw`용 Kafka consumer group
  - RawEvent 스키마 + append-only 저장
  - (`sourceSystem`, `eventId`) 기반 멱등 수집/중복 제거
  - Collector 트랜잭션 경계 확정 (RawEvent 저장까지만 수행)
  - 기본 health/metrics
- 종료 기준:
  - 장애/재시작 테스트에서 이벤트 유실 없음
  - 재처리(replay) 안전성 검증 완료

### Phase 2: 정제 파이프라인
- 산출물:
  - 표준 변환 Refiner 모듈 워커
  - Refiner 비동기 처리 경로 구현 (Kafka consume 또는 NEW 폴링)
  - Timeline/Profile 저장소 스키마 + 계보 추적
  - 선택적 임베딩 + 벡터 upsert 경로
  - Timeline/Profile 이중 모델 처리 규칙 구현 (DevLime=Timeline 중심, Atlas=Profile 중심)
- 종료 기준:
  - 재실행 시 정제 결과 결정론적 일치
  - 주체/기간 필터 기반 Timeline/Profile 조회 지원

### Phase 3: 분석 오케스트레이션
- 산출물:
  - `POST /analysis-jobs`, `GET /analysis-jobs/{jobId}`
  - 프롬프트 조립 + 초안 생성 Brain 모듈 워커
  - 버전 관리되는 초안 Report 저장소
  - FIFO 큐 실행기 + `max_concurrency` 운영 설정 (v1 기본값 1)
  - DevLime용 기본 분석 템플릿 2종 (`Member 평가`, `Daily Scrum 점검`) 탑재
- 종료 기준:
  - 요청부터 초안 저장까지 end-to-end 처리 완료
  - 일시 장애에 대한 재시도 안전성 확보

### Phase 4: 검증 루프 + 알림
- 산출물:
  - Verify request/result Kafka 계약 구현
  - PASS/FAIL 처리 포함 Verifier 연동
  - `analysis.job.completed` 발행 및 리포트 최종화
- 종료 기준:
  - PASS 시 최종 확정
  - FAIL 시 제한된 재시도 후 소진 시 종료 실패 처리

### Phase 5: 안정화 및 출시
- 산출물:
  - Authn/Authz 기본선, PII 제어, Rate Limit
  - 모니터링/알림 연동, 운영 런북, 백필/리플레이 도구
  - 부하/성능 테스트 및 DR 체크리스트
- 종료 기준:
  - 스테이징에서 SLO/SLA 달성
  - 운영 준비성 승인 완료

## 11. 미결정 사항
- 검증 정책 소유 주체 (도메인 팀 vs 플랫폼 팀)
- 표준 프롬프트 템플릿 및 도메인별 평가 루브릭

## 12. 가정
- Kafka 클러스터 및 토픽 거버넌스가 이미 준비되어 있음
- LLM 제공자가 생성 API와 임베딩 API를 모두 지원함
- 업무 시스템이 최소 공통 필드(`eventId`, `eventType`, `occurredAt`)를 안정적으로 제공함
