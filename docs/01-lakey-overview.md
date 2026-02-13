# 01. Lakey Overview

## 목적
Lakey는 업무 시스템 이벤트를 수집/정제/분석하여 의사결정에 필요한 인사이트를 제공하는 백엔드 서비스입니다.

## 핵심 가치
- 시스템 독립성: 특정 업무 시스템에 종속되지 않는 연동 구조
- 분석 유연성: Timeline(이력 기반) + Profile(최신 상태 기반) 동시 지원
- 확장 가능성: 단일 서비스 내부 모듈 분리로 향후 독립 서비스 분리 가능

## 범위 (현재 구현 기준)
- RawEvent 수집(HTTP)
- RawEvent -> Timeline/Profile 정제
- AnalysisJob 비동기 실행
- AnalysisJob 단발/주기 실행 및 pause/resume
- 대상 기반 분석(`subjectType`, `subjectIds`)
- 단일 서비스 내부 모듈(`collector`, `refiner`, `brain`) 운영

참고:
- Lakey 플랫폼은 Timeline/Profile 모두 지원합니다.
- DevLime 연동의 현재 대상은 Timeline only입니다.
- Atlas 연동은 Profile 중심으로 확장 예정입니다.

## 핵심 개념
- RawEvent: 원본 이벤트(변경 없이 저장)
- Timeline: 특정 시점에 발생한 사건 기록
- Profile: 주체의 최신 상태 스냅샷
- AnalysisJob: 비동기 분석 요청 단위

## 시스템 컨텍스트
- Business Systems: 소스 이벤트 생산/소비
- Collector: RawEvent 수신 및 멱등 저장
- Refiner: RawEvent -> Timeline/Profile 변환
- Brain: 분석 작업 실행/이력/결과 관리
- LLM Provider: 생성/요약/추론
- Store Layer: `*Jpo`, Repository, Gateway 기반 영속화

## 도메인 관점
- DevLime: 현재는 Timeline만 대상
- Atlas: Profile 중심 분석 비중이 높을 것으로 가정 (상세는 추후 보강)
