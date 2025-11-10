# YouTube Investment Analyzer

유튜브 채널 기반 투자 정보 수집 및 분석 안드로이드 앱

## 개요

YouTube Investment Analyzer는 투자 관련 YouTube 채널의 콘텐츠를 자동으로 수집하고, AI를 통해 분석하여 투자 인사이트를 제공하는 Android 애플리케이션입니다.

### 주요 기능

- 📺 **YouTube 채널 관리**: 주제별 YouTube 채널 구독 및 관리
- 🎙️ **음성-텍스트 변환**: 동영상 음성을 텍스트로 자동 변환
- 🤖 **AI 분석**: Gemini 2.5 Flash를 사용한 콘텐츠 분석
- 📊 **일일 리포트**: 매일 종합 투자 방향 리포트 생성
- 💹 **실시간 시장 데이터**: 주식, 환율, 암호화폐 실시간 정보
- 📱 **반응형 UI**: 스마트폰과 태블릿 모두 지원
- 🔔 **스마트 알림**: 투자 신호 및 리스크 경고 알림

## 기술 스택

### Architecture
- **MVVM + Clean Architecture**: 관심사 분리와 테스트 용이성
- **Plugin System**: 확장 가능한 플러그인 아키텍처
- **Dependency Injection**: Hilt를 사용한 의존성 주입

### Core Technologies
- **Kotlin**: 100% Kotlin으로 개발
- **Jetpack Compose**: 선언적 UI 프레임워크
- **Coroutines & Flow**: 비동기 프로그래밍
- **Room Database**: 로컬 데이터 저장소
- **WorkManager**: 백그라운드 작업 스케줄링

### APIs & Services
- **Gemini 2.5 Flash API**: AI 분석 엔진
- **YouTube Data API v3**: YouTube 콘텐츠 수집
- **Google Speech-to-Text**: 음성 인식
- **Real-time Market Data**: 실시간 시장 정보

## 프로젝트 구조

```
YouTubeInvestmentAnalyzer/
├── app/
│   └── src/
│       └── main/
│           └── java/com/yourinvestment/analyzer/
│               ├── plugin/               # 플러그인 시스템
│               │   ├── base/            # 플러그인 인터페이스
│               │   ├── youtube/         # YouTube 플러그인
│               │   └── PluginManager.kt # 플러그인 관리자
│               ├── data/                # 데이터 레이어
│               │   ├── api/            # API 클라이언트
│               │   ├── database/       # Room 데이터베이스
│               │   └── repository/     # 리포지토리
│               ├── domain/              # 도메인 레이어
│               │   ├── model/          # 도메인 모델
│               │   └── usecase/        # 유스케이스
│               ├── presentation/        # 프레젠테이션 레이어
│               │   ├── ui/             # Compose UI
│               │   └── viewmodel/      # ViewModels
│               ├── analysis/            # 분석 엔진
│               │   └── engine/         # Gemini 분석 엔진
│               └── service/             # 백그라운드 서비스
│                   ├── NotificationService.kt
│                   └── NotificationWorker.kt
```

## 설치 및 실행

### 사전 요구사항

- Android Studio Hedgehog 이상
- JDK 17
- Android SDK 34
- Kotlin 1.9.22

### API 키 설정

1. 환경 변수 설정:
```bash
export GEMINI_API_KEY="your-gemini-api-key"
export YOUTUBE_API_KEY="your-youtube-api-key"
```

2. 또는 `local.properties` 파일에 추가:
```properties
GEMINI_API_KEY=your-gemini-api-key
YOUTUBE_API_KEY=your-youtube-api-key
```

### 빌드 및 실행

```bash
# 프로젝트 클론
git clone https://github.com/yourusername/YouTubeInvestmentAnalyzer.git

# Android Studio에서 프로젝트 열기
# File -> Open -> YouTubeInvestmentAnalyzer 폴더 선택

# 빌드 및 실행
# Run -> Run 'app' 또는 Shift + F10
```

## 주요 화면

### 1. 홈 화면
- 일일 투자 리포트
- 최신 투자 신호
- 주요 시장 지표

### 2. 채널 관리
- YouTube 채널 추가/삭제
- 카테고리별 채널 분류
- 채널 활성화/비활성화

### 3. 분석 결과
- AI 분석 결과 조회
- 감정 분석 및 팩트 체크
- 투자 인사이트

### 4. 포트폴리오
- 포트폴리오 관리
- 리스크 분석
- 수익률 추적

### 5. 실시간 시장 데이터
- 주요 지수 (KOSPI, KOSDAQ, DOW, NASDAQ)
- 주식 가격
- 환율 정보
- 암호화폐 가격

## 플러그인 시스템

앱은 확장 가능한 플러그인 아키텍처를 채택하여 새로운 기능을 쉽게 추가할 수 있습니다.

### 플러그인 타입

- **ContentSourcePlugin**: 콘텐츠 수집 플러그인
- **AnalysisEngine**: 분석 엔진 플러그인
- **TranscriptionPlugin**: 음성 변환 플러그인

### 커스텀 플러그인 개발

```kotlin
class CustomPlugin : ContentSourcePlugin {
    override val id = "custom-plugin"
    override val name = "Custom Plugin"
    override val version = "1.0.0"
    override val capabilities = setOf(PluginCapability.CONTENT_FETCH)
    
    override suspend fun fetchContent(params: FetchParams): Flow<Content> {
        // 구현
    }
}
```

## 테스트

```bash
# Unit 테스트 실행
./gradlew test

# Android 테스트 실행
./gradlew connectedAndroidTest

# 전체 테스트 실행
./gradlew check
```

## 성능 최적화

- **ProGuard/R8**: 코드 난독화 및 최적화
- **Bundle Split**: APK 크기 최적화
- **Lazy Composition**: UI 성능 향상
- **Image Caching**: 이미지 로딩 최적화

## 보안

- API 키는 환경 변수로 관리
- ProGuard를 통한 코드 난독화
- 네트워크 통신 암호화 (HTTPS)
- 민감한 데이터 암호화 저장

## 기여하기

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 라이선스

이 프로젝트는 MIT 라이선스 하에 있습니다. 자세한 내용은 [LICENSE](LICENSE) 파일을 참조하세요.

## 문의

프로젝트 관련 문의사항이 있으시면 이슈를 생성해주세요.

## 개발 로드맵

- [x] 기본 플러그인 시스템
- [x] YouTube 콘텐츠 수집
- [x] Gemini AI 분석
- [x] 반응형 UI (태블릿 지원)
- [x] 실시간 시장 데이터
- [x] 향상된 알림 시스템
- [ ] 다국어 지원
- [ ] 소셜 미디어 공유
- [ ] 고급 차트 기능
- [ ] 백테스팅 기능