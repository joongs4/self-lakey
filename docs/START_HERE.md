# START_HERE

이 문서는 Lakey 문서의 진입점입니다.
작업을 시작할 때는 이 문서만 먼저 읽고, 목적에 맞는 문서를 선택해 확인합니다.

## 사용 규칙
- 1. 항상 이 문서를 먼저 확인합니다.
- 2. 작업 목적에 맞는 상세 문서를 읽습니다.
- 3. 구현 변경이 생기면 관련 문서를 함께 업데이트합니다.
- 4. 문서와 코드가 다르면 코드를 기준으로 문서를 즉시 수정합니다.

## 문서 맵
- `docs/01-lakey-overview.md`
  - Lakey 개념, 목표, 범위, 핵심 용어
- `docs/02-architecture.md`
  - 시스템 설계, 모듈 경계, 처리 흐름, 도메인 모델 요약, API/운영 절차
- `docs/03-coding-conventions.md`
  - 네이밍/패키지/레이어 규칙, 개발/문서 갱신 규칙
- `docs/04-devlime.md`
  - DevLime 도메인 해석, 매핑/분석 규칙, 프롬프트 컨텍스트 규칙
- `docs/05-atlas.md`
  - Atlas 전용 문서 자리 (현재 초안/보강 예정)
- `docs/06-samples.md`
  - 샘플 파일 목록, RawEvent/Refiner/AnalysisJob 실행 예시

## 시작 시 추천 절차
- 기능 변경: `02-architecture` -> `03-coding-conventions` -> 관련 도메인 문서
- DevLime 분석/변환 변경: `04-devlime` -> `06-samples` -> `02-architecture`
- 신규 연동(예: Atlas) 설계: `01-lakey-overview` -> `02-architecture` -> `05-atlas`
- Collector/Refiner/Brain 플로우 확인: `02-architecture`를 우선 확인

## Codex 작업 지시 예시
- "`docs/START_HERE.md` 먼저 읽고, 관련 문서 확인 후 작업해줘"
- "`docs/START_HERE.md` 기준으로 필요한 문서 업데이트까지 해줘"

## 유지보수 메모
- 문서는 `docs/` 디렉터리 기준으로 관리합니다.
- 구현 변경 시 관련 문서를 함께 업데이트합니다.
