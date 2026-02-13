# DevLime Scenario Sample

목표 시나리오:
- 스크럼팀 `AB_DEV_001`
- `SP-001`은 종료(DONE)
- `SP-002`는 진행 중(IN_PROGRESS)
- 팀원 3명 근태/업무 상태가 서로 다름

팀원별 평가 포인트:
- `CS_1`: 근태 정상(ON_TIME), 작업 완료 이벤트 존재 (상대적으로 긍정 평가)
- `MH_1`: 지각(LATE), 작업이 아직 IN_PROGRESS (지연 리스크)
- `JH_1`: 휴가(VACATION), 기존 작업 완료 이력 + 신규 작업 배정 (가용성 확인 필요)

파일 구성:
- `01`~`11`: 1회차 스프린트 생성/진행/완료
- `12`~`20`: 2회차 스프린트 진행 중 이벤트 + 3인 근태/업무 편차

실행:
- `./examples/devlime-scenario/ingest-all.sh`
- 기본 URL은 `http://localhost:8080`
- 다른 URL 사용 시: `./examples/devlime-scenario/ingest-all.sh http://localhost:8081`
