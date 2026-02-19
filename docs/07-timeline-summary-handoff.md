# 07. TimelineSummary Handoff

## 목적
TimelineSummary/TimelineSummaryJob의 현재 구현 상태와 운영 기준을 정리합니다.

## 한눈에 보기
```mermaid
flowchart TD
  A[TimelineSummaryJob 등록] --> B[status=ACTIVE 저장]
  B --> C[Worker 주기 스캔]
  C --> D[직전 완료 구간 계산]
  D --> E[Timeline 조회]
  E --> F[Summary description 생성]
  F --> G[동일 scope Summary upsert]
  G --> H[AnalysisJob 컨텍스트에서 Summary 우선 사용]
```

## 현재 구현 기준
- `TimelineSummary`
  - 유니크 키: (`subjectType`, `subjectId`, `category`, `periodType`, `summarizedFrom`, `summarizedTo`)
  - 변경 감지 시 `version` 증가, 동일 description이면 업데이트 생략
- `TimelineSummaryJob`
  - 상태: `ACTIVE`, `PAUSED`, `DEPRECATED`
  - API: 생성/조회/일시정지/재개/수동 1회 실행(`run-once`)
  - 워커: `lakey.timeline-summary.worker.fixed-delay-ms` 간격으로 ACTIVE Job 처리
- 기간 경계
  - WEEKLY: 월요일 00:00 <= `occurredAt` < 다음 월요일 00:00
  - MONTHLY: 1일 00:00 <= `occurredAt` < 다음 달 1일 00:00
- ACTIVE Job 중복 방지
  - 애플리케이션 로직에서 동일 scope(`subjectType`, `subjectId`, `category`, `periodType`) ACTIVE 1개만 허용

## 필드 요약표
| 구분 | 필드 | 의미 |
|---|---|---|
| Summary 식별축 | `subjectType`, `subjectId`, `category` | 요약 대상 축 |
| 기간 타입 | `periodType` | 요약 기간 종류 (`MONTHLY`, `WEEKLY`) |
| 기간 범위 | `summarizedFrom`, `summarizedTo` | 해당 Summary가 커버하는 시간 범위 |
| 추적 | `registeredOn`, `modifiedOn` | 생성/수정 추적 시각 |
| Job 정책 | `schedule`, `status` | 요약 실행 주기 및 상태 |

## API 요약
- `POST /api/v1/timeline-summary-jobs`
- `GET /api/v1/timeline-summary-jobs`
- `GET /api/v1/timeline-summary-jobs/{jobId}`
- `POST /api/v1/timeline-summary-jobs/{jobId}:pause`
- `POST /api/v1/timeline-summary-jobs/{jobId}:resume`
- `POST /api/v1/timeline-summary-jobs/{jobId}:run-once`

## 코드 기준 위치
- `src/main/java/com/lakey/api/TimelineSummaryJobController.java`
- `src/main/java/com/lakey/brain/TimelineSummaryJobService.java`
- `src/main/java/com/lakey/model/TimelineSummary.java`
- `src/main/java/com/lakey/model/analysis/TimelineSummaryJob.java`
- `src/main/java/com/lakey/store/entity/TimelineSummaryJpo.java`
- `src/main/java/com/lakey/store/entity/TimelineSummaryJobJpo.java`
- `src/main/java/com/lakey/store/repository/TimelineSummaryRepository.java`
- `src/main/java/com/lakey/store/repository/TimelineSummaryJobRepository.java`
- `src/main/java/com/lakey/store/gateway/DomainEventStore.java`
- `src/main/java/com/lakey/store/gateway/TimelineSummaryJobStore.java`
- `src/main/java/com/lakey/store/DomainEventService.java`
