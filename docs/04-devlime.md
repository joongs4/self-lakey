# 04. DevLime

## 목적
DevLime 연동에서 팀/구성원 이벤트를 **Timeline으로만** 정제하고, PM 관점 분석에 활용합니다.

## 현재 대상 모델
- DevLime 대상 모델: `Timeline` only
- DevLime에서 `Profile`은 현재 생성/분석 대상이 아닙니다.

## 분석 관점
- Member 관점
  - 근태 상태
  - 업무 진행/지연/완료
- ScrumTeam 관점
  - Sprint 상태 흐름
  - Daily Scrum 리스크/요약

## Timeline 컨텍스트 규칙
- 날짜 단위 그룹
- 날짜 내에서는 발생 순서 유지
- 라인 형식: `[Type:Id]description`
- `description`은 한 줄 자연어
- 날짜/시간은 `occurredAt`에서 관리하고 description에는 중복 기입 최소화

## SubjectType / Timeline Category
- SubjectType: `Member`, `ScrumTeam`
- Category는 enum 고정이 아니라 확장 가능한 문자열로 운영

| SubjectType | Timeline Category (현재 사용) | 설명 |
|---|---|---|
| `Member` | `Attendance` | 출근/지각/휴가/결근 등 근태 이벤트 |
| `Member` | `Work` | backlog/task 진행/완료/지연 등 업무 이벤트 |
| `ScrumTeam` | `Sprint` | 스프린트 생성/상태 변경/요약 이벤트 |
| `ScrumTeam` | `Attendance` | 팀 단위 인력 공백/근태 이슈 요약 이벤트 |
| `ScrumTeam` | `Profile` | 해당 스크럼팀의 상태/특징/설명성 정보를 나타내는 팀 프로필 이벤트 |

## 변환 규칙 (현재)
- Converter가 `supports(rawEvent)`로 처리 가능 여부 판단
- RawEvent 1건이 0..N개의 Timeline으로 변환될 수 있음
- 지원 대상이 아니면 `SKIPPED`
- 일부 실패 시 `FAILED` + 오류 메타데이터 기록

## 프롬프트 정책
- 기본 헤더
  - `### [Role]`
  - `### [Instruction]`
  - `### [CONTEXT]`
- 한국어 응답
- 모르는 내용은 모른다고 응답

## 참고 파일
- `examples/devlime-rich/`
- `examples/devlime-scenario/`
