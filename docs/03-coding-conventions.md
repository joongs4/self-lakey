# 03. Coding Conventions

## 네이밍 규칙
- 도메인 모델: suffix 없음
  - 예: `AnalysisJob`, `RawEvent`, `Timeline`, `Profile`
- JPA 영속 모델: `Jpo` suffix
  - 예: `AnalysisJobJpo`, `RawEventJpo`

## 레이어 경계
- `Jpo` 사용은 Store 레이어 내부로 제한
  - `com.lakey.store.entity`
  - `com.lakey.store.repository`
  - `com.lakey.store.gateway`
- 상위 레이어(`api`, `collector`, `refiner`, `brain`)는 도메인 모델 사용

## 패키지 원칙
- 저장 관련 공통 패키지: `com.lakey.store`
- 도메인 분석 모델: `com.lakey.model.analysis`
- API DTO와 도메인 모델을 혼용하지 않음

## 상태/처리 규칙
- RawEvent status: `NEW|PROCESSED|FAILED|SKIPPED`
- AnalysisJob status: `PENDING|PAUSED|RUNNING|SUCCEEDED|FAILED`
- AnalysisJob executionMode: `ONCE|PERIODIC`

## 문서 갱신 규칙
- 코드 변경 시 아래 문서 동시 갱신
  - 구조 변경: `02-architecture.md`
  - 도메인 변경: `01-lakey-overview.md` + 도메인 문서
  - 샘플 변경: `06-samples.md`
- 작업 이력/현재 상태는 관련 문서(`02-architecture.md`, 도메인 문서)에 즉시 반영
