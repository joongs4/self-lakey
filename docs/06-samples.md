# 06. Samples

## 목적
샘플 데이터의 의도와 사용법을 빠르게 확인하기 위한 문서입니다.

## 샘플 그룹
- `examples/devlime-daily-scrum-raw-event.json`
  - 단일 RawEvent ingest 테스트용
- `examples/devlime-rich/`
  - 다양한 이벤트 유형/중복/미지원 이벤트 포함
  - `ingest-all.sh` 제공
- `examples/devlime-scenario/`
  - Sprint 1 종료 + Sprint 2 진행 시나리오
  - 구성원 3명(근태/업무 상태 다양성) 포함
  - `ingest-all.sh` 제공

## 실행 예시
```bash
./gradlew bootRun
curl -X POST http://localhost:8080/api/v1/raw-events:ingest \
  -H "Content-Type: application/json" \
  --data @examples/devlime-daily-scrum-raw-event.json
```

## Refiner 즉시 실행/확인
```bash
curl -X POST http://localhost:8080/api/v1/debug/refiner:run-once
curl "http://localhost:8080/api/v1/debug/raw-events?limit=50&status=NEW"
curl "http://localhost:8080/api/v1/debug/timelines?limit=50"
curl "http://localhost:8080/api/v1/debug/timeline-summaries?limit=50"
curl "http://localhost:8080/api/v1/debug/profiles?limit=50"
```

## 시나리오 일괄 적재
```bash
bash examples/devlime-scenario/ingest-all.sh
bash examples/devlime-rich/ingest-all.sh
```

## AnalysisJob 샘플 등록
```bash
curl -sS -X POST http://localhost:8080/api/v1/analysis-jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "requestedBy": "pm_yh",
    "goal": "오늘 데일리 스크럼에서 다룰 핵심 토픽 제안",
    "analysisType": "DAILY_SCRUM_TOPIC_PROPOSAL",
    "subjectType": "ScrumTeam",
    "subjectIds": ["AB_DEV_001"],
    "inputScope": {
      "analysisRangeStartAt": "2026-01-01T00:00:00+09:00",
      "analysisRangeEndAt": "2026-02-18T23:59:59+09:00",
      "summaryPeriodTypePriority": ["MONTHLY", "WEEKLY"]
    },
    "maxRetries": 1,
    "executionMode": "ONCE"
  }'

curl -sS -X POST http://localhost:8080/api/v1/analysis-jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "requestedBy": "pm_yh",
    "goal": "직원별 근태 및 업무 기반 상태 요약",
    "analysisType": "MEMBER_STATUS_SUMMARY",
    "subjectType": "Member",
    "subjectIds": ["CS_1", "MH_1", "JH_1"],
    "inputScope": {
      "analysisRangeStartAt": "2026-01-01T00:00:00+09:00",
      "analysisRangeEndAt": "2026-02-18T23:59:59+09:00",
      "summaryPeriodTypePriority": ["MONTHLY", "WEEKLY"]
    },
    "maxRetries": 1,
    "executionMode": "ONCE"
  }'
```

`inputScope` 필드 설명:
- `analysisRangeStartAt`, `analysisRangeEndAt`
  - AnalysisJob 컨텍스트 생성 대상 기간(ISO-8601 `OffsetDateTime`)
- `summaryPeriodTypePriority`
  - TimelineSummary periodType 우선순위
  - 예: `["SPRINT", "MONTHLY", "WEEKLY"]`

프롬프트 로그 확인:
- 애플리케이션 로그에서 `FINAL_PROMPT jobId=...` 라인 확인

## TimelineSummaryJob 샘플 등록/실행
```bash
curl -sS -X POST http://localhost:8080/api/v1/timeline-summary-jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "subjectType": "ScrumTeam",
    "subjectId": "AB_DEV_001",
    "category": "Sprint",
    "periodType": "WEEKLY",
    "schedule": "DEFAULT"
  }'

curl -sS http://localhost:8080/api/v1/timeline-summary-jobs?status=ACTIVE

# 즉시 1회 생성
curl -sS -X POST http://localhost:8080/api/v1/timeline-summary-jobs/{jobId}:run-once

# 생성된 요약 확인
curl -sS "http://localhost:8080/api/v1/debug/timeline-summaries?limit=50"
```

## 점검 포인트
- RawEvent 상태 전이(`NEW/PROCESSED/FAILED/SKIPPED`)
- Timeline 생성 수와 description 포맷
- Profile upsert 반영 여부
- AnalysisJob 대상별 실행 결과 병합 여부
