<div align="center">

<a href="https://www.peakda.com"><img src="https://raw.githubusercontent.com/peakda/.github/main/profile/assets/banner.png" width="100%" alt="벚꽃도 단풍도, 보기 좋은 때에. 계절 명소의 타이밍을 한눈에"></a>

<h1>PEAKDA Server</h1>

<p><b>지금 가면, 피어 있을까?</b><br>전국 꽃·단풍 명소의 절정 시기를 매일 계산하는 서버</p>

<p>
  <a href="https://github.com/peakda/peakda-server/releases"><img src="https://img.shields.io/github/v/release/peakda/peakda-server?style=flat-square&color=2A5012" alt="Release"></a>
  <a href="https://github.com/peakda/peakda-server/actions/workflows/deploy-prod-oci.yml"><img src="https://img.shields.io/github/actions/workflow/status/peakda/peakda-server/deploy-prod-oci.yml?branch=main&style=flat-square&label=deploy" alt="Deploy"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 3.5">
</p>

[웹](https://www.peakda.com) · [Android](https://play.google.com/store/apps/details?id=com.peakda.app) · [프론트엔드](https://github.com/peakda/peakda-front)

</div>

<br>

꽃은 1~2주면 집니다. PEAKDA는 기온, 기상청 관측, 축제 일정에 다녀온 사람들의 기록을 더해 명소마다 지금 어떤 상태인지, 언제 절정인지 알려줍니다.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#EEF6E6", "primaryBorderColor": "#8BC269", "primaryTextColor": "#23420F", "lineColor": "#8BC269"}}}%%
flowchart LR
  W["기온 · 예보"] --> E
  O["기상청 꽃·단풍 관측"] --> E
  F["꽃축제 일정"] --> E
  R["방문 기록"] --> E
  E["<b>개화 상태 계산</b><br/>매일 오전 7시"] --> M["지도 · 검색"]
  E --> X["탐색 추천"]
  E --> N["절정 임박 알림"]
  style E fill:#2A5012,stroke:#2A5012,color:#FFFFFF
```

## 무엇을 하나요

- **개화 예측**: 벚꽃부터 동백까지 15종을 개화 전, 이르다, 시작, 절정, 늦었다의 다섯 단계로 판정합니다.
- **지도와 탐색**: 지금 절정인 곳, 다음 주에 갈 만한 곳, 진행 중인 축제를 보여줍니다.
- **방문 기록**: 다녀온 사람이 남긴 사진과 개화 상태가 피드에 쌓이고, 다음 예측의 근거가 됩니다.
- **알림**: 찜한 명소의 절정이 다가오면 푸시를 보냅니다.

## 시작하기

JDK 21과 Docker가 필요합니다. 기동 전에 [`application.yml`](src/main/resources/application.yml)에서 기본값이 없는 환경변수(`JWT_SECRET`, 소셜 로그인 키, 공공데이터 인증키 등)를 설정합니다.

```bash
git clone https://github.com/peakda/peakda-server.git
cd peakda-server
docker compose up -d
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| **서버** | Kotlin, Java 21, Spring Boot, Spring Security, JPA, QueryDSL |
| **데이터** | PostgreSQL, Redis, Liquibase, S3 호환 스토리지 |
| **외부 연동** | 기상청, 한국관광공사, 공공데이터포털, FCM |
| **운영** | Docker, Caddy, GitHub Actions |
