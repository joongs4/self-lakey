# Lakey Monolith Module Skeleton (Spring Boot)

이 스켈레톤은 단일 Lakey 서비스 내부에 아래 모듈을 분리한 구조입니다.

- `com.lakey.collector`: RawEvent 수집/멱등 처리 스텁
- `com.lakey.refiner`: DevLime v1 하드코딩 변환기 (`RawEvent -> Timeline/Profile`) + 비동기 워커
- `com.lakey.brain`: 분석 오케스트레이션 스텁
- `com.lakey.api`: RawEvent 인입 API (`POST /api/v1/raw-events:ingest`)
- `com.lakey.api`: AnalysisJob API (`POST /api/v1/analysis-jobs`, `GET /api/v1/analysis-jobs/{jobId}`)

## 목표

- 지금은 단일 배포(모놀리식)로 운영
- 추후 `collector/refiner/brain`을 독립 서비스로 분리 가능한 코드 경계 유지
- Collector와 Refiner 트랜잭션 분리 (Collector는 RawEvent 저장 후 종료)
- Converter 라우팅: 각 Converter가 `supports(rawEvent)`로 매칭 판단
- 하나의 RawEvent에서 Timeline/Profile이 0..N으로 생성될 수 있음

## 샘플 요청

`examples/devlime-daily-scrum-raw-event.json`를 요청 바디로 사용

## 실행

- Gradle 기반
- `./gradlew bootRun` 또는 `gradle bootRun`
- Refiner 입력 모드 설정: `lakey.refiner.input.mode`
  - `POLLING` (기본): RawEvent `NEW` 상태 폴링
  - `KAFKA`: 현재 빌드에서는 워커 스텁만 제공 (consumer 미구현)

## 확인 API

- `POST /api/v1/raw-events:ingest`
- `GET /api/v1/raw-events/state`
- `POST /api/v1/raw-events/{sourceSystem}/{eventId}:requeue`
- `GET /api/v1/debug/raw-events?limit=50&status=NEW`
- `GET /api/v1/debug/timelines?limit=50`
- `GET /api/v1/debug/profiles?limit=50`
- `POST /api/v1/debug/refiner:run-once`
- `POST /api/v1/analysis-jobs`
- `GET /api/v1/analysis-jobs/{jobId}`

## 빠른 테스트 순서

1. RawEvent 적재
2. `POST /api/v1/debug/refiner:run-once` 호출 (POLLING 모드에서 즉시 변환)
3. `GET /api/v1/debug/timelines`로 변환 결과 확인
4. `GET /api/v1/debug/profiles`로 스냅샷 결과 확인

## AnalysisJob 샘플 등록

### 1) 데일리 스크럼 토픽 제안

```bash
curl -sS -X POST http://localhost:8080/api/v1/analysis-jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "requestedBy": "pm_yh",
    "goal": "오늘 데일리 스크럼에서 다룰 핵심 토픽 제안",
    "analysisType": "DAILY_SCRUM_TOPIC_PROPOSAL",
    "inputScope": {
      "teamId": "AB_DEV_001",
      "timelineLimit": 20
    },
    "maxRetries": 1
  }'
```

### 2) 직원별 근태+업무 상태 요약

```bash
curl -sS -X POST http://localhost:8080/api/v1/analysis-jobs \
  -H 'Content-Type: application/json' \
  -d '{
    "requestedBy": "pm_yh",
    "goal": "직원별 근태 및 업무 기반 상태 요약",
    "analysisType": "MEMBER_STATUS_SUMMARY",
    "inputScope": {
      "memberIds": ["CS_1", "MH_1", "JH_1"],
      "timelineLimit": 50
    },
    "maxRetries": 1
  }'
```

프롬프트 로그 확인:
- 애플리케이션 로그에서 `FINAL_PROMPT jobId=...` 라인을 확인

## AnalysisJob 모델

- `AnalysisJob` 1 : N `AnalysisJobExecution`
- `AnalysisJobExecution` 1 : N `AnalysisHistory`
- `AnalysisJobExecution` 1 : N `AnalysisResult`(추상)
- `AnalysisHistory` 1 : 1 `AnalysisResult` (pair)
- `AnalysisHistory` 1 : 0..1 `AnalysisVerification`
