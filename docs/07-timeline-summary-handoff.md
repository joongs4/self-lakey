# 07. TimelineSummary Handoff (임시)

## 목적
TimelineSummary 관련 최종 합의사항만 정리한 작업 기준 문서입니다.

## 한눈에 보기
```mermaid
flowchart TD
  A[TimelineSummaryJob v1 등록] --> B[v1 Task 생성/소비]
  B --> C{신규 Job 등록 요청}
  C -->|아니오| D[v1 주기 실행 지속]
  C -->|예| E{subjectType/subjectId/category/periodType 동일?}

  E -->|아니오| F[별개 Job으로 신규 생성]
  F --> G[v1과 독립적으로 Task 생성/소비]

  E -->|예| H[v2 버전 업으로 처리]
  H --> I[v1 상태 INACTIVE]
  I --> J[v1 미처리 Task CANCEL]
  J --> K{기존 TimelineSummary 처리 정책}
  K -->|REPLACE| L[v1 Summary 삭제]
  K -->|KEEP| M[v1 Summary 유지]
  L --> N[v2 Task 생성/소비]
  M --> N
  N --> O[v2 기준 Summary 저장/갱신]
```

## 최종 합의사항
- `TimelineSummary` 핵심 필드
  - `subjectType`, `subjectId`, `category`, `periodType`
  - `summarizedFrom`, `summarizedTo`
  - `description`, `version`
  - `registeredOn`, `modifiedOn`
- `TimelineSummary` 유니크 키
  - (`subjectType`, `subjectId`, `category`, `periodType`, `summarizedFrom`, `summarizedTo`)
- `TimelineSummaryJob` 핵심 필드
  - `subjectType`, `subjectId`, `category`, `periodType`, `schedule`, `status`
- Job 변경 정책
  - in-place 수정 없이 신규 Job 생성 + 기존 Job 비활성화

## 필드 요약표
| 구분 | 필드 | 의미 |
|---|---|---|
| Summary 식별축 | `subjectType`, `subjectId`, `category` | 요약 대상 축 |
| 기간 타입 | `periodType` | 요약 기간 종류 (`MONTHLY`, `WEEKLY`, `SPRINT` 등) |
| 기간 범위 | `summarizedFrom`, `summarizedTo` | 해당 Summary가 커버하는 시간 범위 |
| 추적 | `registeredOn`, `modifiedOn` | 생성/수정 추적 시각 |
| Job 정책 | `schedule`, `status` | 요약 실행 주기 및 상태 |

## 코드 기준 위치
- `src/main/java/com/lakey/model/TimelineSummary.java`
- `src/main/java/com/lakey/model/analysis/TimelineSummaryJob.java`
- `src/main/java/com/lakey/store/entity/TimelineSummaryJpo.java`
- `src/main/java/com/lakey/store/entity/TimelineSummaryJobJpo.java`
- `src/main/java/com/lakey/store/repository/TimelineSummaryRepository.java`
- `src/main/java/com/lakey/store/repository/TimelineSummaryJobRepository.java`
- `src/main/java/com/lakey/store/gateway/DomainEventStore.java`
- `src/main/java/com/lakey/store/gateway/TimelineSummaryJobStore.java`
- `src/main/java/com/lakey/store/DomainEventService.java`
