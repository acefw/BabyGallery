# BabyGallery - Architecture & Development Guide

> AI 에이전트가 이 프로젝트를 이해하고 개발할 수 있도록 작성된 문서입니다.

## 프로젝트 개요

**ShowU Baby (보여줄게)** - 아기/유아 전용 사진/동영상 뷰어 앱.
부모가 사진을 선택하면 아기가 스와이프로 안전하게 감상. 뒤로가기 차단, PIN 잠금, 전체화면.

- **패키지명**: `com.babygallery`
- **최소 SDK**: 24 (Android 7.0)
- **타겟 SDK**: 35 (Android 15)
- **언어**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **빌드 시스템**: Gradle Kotlin DSL

---

## 프로젝트 구조

```
app/src/main/java/com/babygallery/
├── MainActivity.kt                    # AppCompatActivity, 몰입모드, 언어 적용, Coil 초기화
├── data/
│   ├── Folder.kt                      # @Serializable 폴더 데이터 클래스
│   └── MediaPreferences.kt            # DataStore 기반 영구 저장소
├── navigation/
│   └── NavGraph.kt                    # Compose Navigation 라우팅
├── viewmodel/
│   └── GalleryViewModel.kt            # 중앙 상태 관리 (폴더, 미디어, 설정)
└── ui/
    ├── screen/
    │   ├── SetupScreen.kt             # 사진 관리 화면 (폴더 칩, 그리드, FAB)
    │   ├── MediaPickerScreen.kt       # 기기 갤러리에서 사진 선택
    │   ├── BabyViewScreen.kt          # 아기 보기 모드 (잠금, 슬라이드쇼)
    │   ├── SettingsScreen.kt          # 설정 (PIN, 언어, 슬라이드쇼)
    │   ├── AppInfoScreen.kt           # 앱 정보 화면
    │   └── OssLicensesScreen.kt       # 오픈소스 라이선스
    ├── component/
    │   ├── MediaViewer.kt             # 사진 뷰어 (핀치줌, 더블탭, 팬)
    │   ├── VideoPlayer.kt             # ExoPlayer 동영상 재생
    │   ├── MediaThumbnail.kt          # 썸네일 (번호배지, X삭제, 스크롤최적화)
    │   └── PinUnlockDialog.kt         # PIN 입력 다이얼로그
    └── theme/
        ├── Color.kt
        └── Theme.kt

app/src/main/res/
├── values/strings.xml                 # 영어 문자열
├── values-ko/strings.xml              # 한국어 문자열
├── xml/locales_config.xml             # 지원 언어 (en, ko)
└── drawable/, mipmap-*/               # 앱 아이콘
```

---

## 핵심 데이터 흐름

```
DataStore (MediaPreferences)
    ↕ Flow
GalleryViewModel
    ↕ StateFlow
    ├── _folders: MutableStateFlow<List<Folder>>
    ├── _selectedFolderId: MutableStateFlow<String>
    └── mediaUris: StateFlow<List<Uri>>  ← combine(folders, selectedFolderId)
         ↕ collectAsStateWithLifecycle
    UI Screens (SetupScreen, BabyViewScreen, etc.)
```

### 핵심 상태

| StateFlow | 타입 | 설명 |
|-----------|------|------|
| `folders` | `List<Folder>` | 모든 폴더 목록 |
| `selectedFolderId` | `String` | 현재 선택된 폴더 ID |
| `mediaUris` | `List<Uri>` | 선택된 폴더의 미디어 URI (derived) |
| `isLoading` | `Boolean` | 초기 로딩 상태 |

---

## 네비게이션

```
NavGraph (startDestination: mediaUris 유무에 따라 "setup" 또는 "baby_view")

Routes:
  "setup"         → SetupScreen        (사진 관리)
  "media_picker"  → MediaPickerScreen   (갤러리에서 선택)
  "baby_view"     → BabyViewScreen      (아기 보기)
  "settings"      → SettingsScreen      (설정)
  "app_info"      → AppInfoScreen       (앱 정보)
  "oss_licenses"  → OssLicensesScreen   (라이선스)

흐름:
  setup ──[+버튼]──→ media_picker ──[완료]──→ setup
  setup ──[보여주기]──→ baby_view
  baby_view ──[3초누르기+PIN]──→ setup
  setup ──[⚙️]──→ settings ──→ app_info / oss_licenses
```

**주의**: `startDestination`은 `remember`로 감싸서 폴더 전환 시 재네비게이션 방지.

---

## 데이터 모델

### Folder (`data/Folder.kt`)
```kotlin
@Serializable
data class Folder(
    val id: String,                           // UUID 또는 "default"
    val name: String,                         // 표시 이름
    val uriStrings: List<String> = emptyList() // 미디어 URI 문자열 목록
) {
    companion object {
        const val DEFAULT_ID = "default"      // 삭제 불가능한 기본 폴더
    }
}
```

### MediaPreferences (`data/MediaPreferences.kt`)
DataStore 키:
| 키 | 타입 | 기본값 | 설명 |
|----|------|--------|------|
| `FOLDERS_KEY` | String (JSON) | - | 폴더 목록 직렬화 |
| `SELECTED_FOLDER_ID_KEY` | String | "default" | 선택된 폴더 |
| `PIN_KEY` | String | "1234" | 4자리 PIN |
| `LANGUAGE_KEY` | String | "system" | "system" / "ko" / "en" |
| `SLIDESHOW_ENABLED_KEY` | Boolean | false | 슬라이드쇼 ON/OFF |
| `SLIDESHOW_INTERVAL_KEY` | Int | 5 | 슬라이드쇼 간격(초) |
| `LAST_VIEWED_PAGE_KEY` | Int | 0 | 마지막 본 페이지 |

**마이그레이션**: `FOLDERS_KEY`가 없으면 레거시 `MEDIA_URIS_KEY`에서 기본 폴더로 자동 마이그레이션.

---

## 주요 기능 구현 상세

### 1. 폴더 관리 (SetupScreen + ViewModel)
- 수평 스크롤 `FilterChip` 행으로 폴더 표시
- 선택된 비-기본 폴더를 다시 탭하면 DropdownMenu (이름변경/삭제)
- 폴더 삭제 시: 다른 폴더에서도 참조되지 않는 URI만 권한 해제
- `mediaUris`는 `combine(_folders, _selectedFolderId)`로 파생

### 2. 미디어 선택 (MediaPickerScreen)
- `ContentResolver`로 기기 갤러리 쿼리 (사진+동영상, 최신순)
- `LazyVerticalGrid` 4열, 드래그 다중선택 지원
- 이미 등록된 사진은 초록색 체크 표시
- 선택 완료 시 `viewModel.replaceMediaUris()` 호출

### 3. 아기 보기 모드 (BabyViewScreen)
- `HorizontalPager`로 스와이프
- `BackHandler` 완전 차단
- 3초 롱프레스 감지: `awaitEachGesture` + `touchSlop` 이동 감지
- 롱프레스 성공 → `PinUnlockDialog` → PIN 일치 시 설정 화면
- 슬라이드쇼: 사진은 간격 후 자동 넘김, 동영상은 재생 종료 후 넘김

### 4. 사진 뷰어 (MediaViewer)
- 핀치줌 (1x~5x), 더블탭 토글 (1x ↔ 2.5x)
- 줌 중 팬 지원, 가장자리에서 페이저 스와이프 허용
- Coil로 화면 크기에 맞춰 로딩 (메모리+디스크 캐시)

### 5. 동영상 재생 (VideoPlayer)
- ExoPlayer (Media3), 보이는 페이지에서만 prepare
- 썸네일 + 재생 버튼 → 탭으로 재생/일시정지
- 슬라이드쇼 모드: 자동 재생, 종료 시 콜백

### 6. 스크롤 성능 최적화
```
SetupScreen / MediaPickerScreen:
  ┌─ gridState.isScrollInProgress 감지
  ├─ loadedUris: Set<Uri> — 이미 로드된 URI 캐시
  ├─ 스크롤 중 + 미로드 → AsyncImage 스킵 (회색 placeholder)
  ├─ 스크롤 중 + 로드완료 → AsyncImage 유지 (Coil 메모리 캐시)
  └─ 스크롤 멈춤 → 전부 AsyncImage 로드

MediaThumbnail:
  ┌─ loadImage=true 일 때만 AsyncImage compose
  ├─ onSuccess → onImageLoaded() 콜백으로 loadedUris에 등록
  ├─ Coil: Size(256,256), allowRgb565(true), memoryCachePolicy ENABLED
  └─ videoFlags: LaunchedEffect(Dispatchers.IO)로 사전 계산, 증분 캐싱
```

### 7. 언어 설정
- `AppCompatActivity` + `AppCompatDelegate.setApplicationLocales()`
- `locales_config.xml`에 en, ko 등록
- DataStore에 "system" / "ko" / "en" 저장
- 앱 시작 시 `applyStoredLanguage()` 호출

### 8. PIN 잠금
- 기본 PIN: "1234"
- 변경: 현재 PIN 확인 → 새 PIN → 재확인 (3단계)
- `PinUnlockDialog`: 4자리 숫자, 비밀번호 마스킹

---

## 의존성

| 라이브러리 | 버전 | 용도 |
|-----------|------|------|
| Compose BOM | 2024.12.01 | UI 프레임워크 |
| Navigation Compose | 2.8.5 | 화면 라우팅 |
| Media3 ExoPlayer | 1.5.1 | 동영상 재생 |
| Coil | 2.7.0 | 이미지 로딩 + 동영상 썸네일 |
| DataStore | 1.1.2 | 영구 저장소 |
| Kotlinx Serialization | 1.7.3 | JSON 직렬화 |
| AppCompat | 1.7.0 | 언어 설정 |

---

## 빌드 & 설치

```bash
# 디버그 빌드
./gradlew assembleDebug

# 릴리스 빌드 (서명 필요)
./gradlew assembleRelease

# 기기 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

릴리스 빌드: `isMinifyEnabled = true`, `isShrinkResources = true`, ProGuard 적용.
ProGuard 규칙: Kotlin Serialization 클래스 보존 (`proguard-rules.pro` 참조).

---

## 권한

| 권한 | 대상 | 용도 |
|------|------|------|
| `READ_MEDIA_IMAGES` | API 33+ | 사진 접근 |
| `READ_MEDIA_VIDEO` | API 33+ | 동영상 접근 |
| `READ_EXTERNAL_STORAGE` | API ≤32 | 미디어 접근 (레거시) |

URI 권한: `takePersistableUriPermission` / `releasePersistableUriPermission`으로 앱 재시작 후에도 접근 유지.

---

## 개발 시 주의사항

1. **startDestination**: `remember`로 감싸야 함. 폴더 전환 시 `mediaUris` 변경으로 재네비게이션 방지.
2. **URI 권한**: 미디어 추가 시 `takePersistableUriPermission`, 모든 폴더에서 제거 시에만 `releasePersistableUriPermission`.
3. **스크롤 최적화**: `isScrollInProgress` + `loadedUris` 패턴. `contentResolver.getType()` 같은 I/O는 UI 스레드에서 호출 금지.
4. **Coil 설정**: `Size(256,256)`, `allowRgb565(true)`, `Precision.INEXACT` — OOM 방지.
5. **ExoPlayer**: 보이는 페이지에서만 prepare, 안 보이면 stop+clearMediaItems.
6. **시스템바**: `MainActivity.onWindowFocusChanged`에서 매번 숨김.
7. **문자열**: 모든 UI 텍스트는 `strings.xml` (EN) + `values-ko/strings.xml` (KO). 하드코딩 금지.
8. **ProGuard**: `@Serializable` 클래스가 난독화되면 JSON 파싱 실패. `proguard-rules.pro` 확인.
