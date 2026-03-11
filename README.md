# ShowU Baby (보여줄게)

아기가 폰으로 사진/동영상을 안전하게 볼 수 있도록 만든 안드로이드 앱입니다.

기본 갤러리 앱은 기능이 너무 많아서 아기가 만지다 보면 앱이 꺼지거나, 삭제하거나, 다른 앱으로 넘어가는 문제가 있습니다.
이 앱은 **부모가 선택한 사진/동영상만** 보여주고, 아기가 실수로 빠져나갈 수 없게 잠금 기능을 제공합니다.

---

## 주요 기능

### 아기 보기 모드
- **좌우 스와이프**로 사진/동영상 넘기기
- **핀치줌** (1x~5x) + **더블탭** 줌 토글
- **뒤로가기 버튼 차단** — 아기가 눌러도 앱이 안 꺼짐
- **전체화면** (상태바, 네비게이션바 숨김)
- 동영상은 **썸네일 + 재생 버튼** 방식 (탭해서 재생/일시정지)
- **3초 길게 누르기 + PIN 번호 입력**으로만 설정 화면 진입 가능

### 사진 관리
- 기기의 모든 사진/동영상에서 보여줄 항목 선택
- **폴더** 기능 — 여러 카테고리로 사진 분류 (기본 폴더 + 사용자 폴더)
- **이미 등록된 사진은 초록색 "등록됨" 표시**로 구분
- **길게 눌러 드래그**하면 여러 장 한번에 선택/해제
- 사진 **생성일 기준 최신순** 정렬
- 개별 사진/동영상 삭제 (X 버튼)
- 번호 배지로 등록 순서 확인
- 썸네일 탭하면 해당 사진부터 아기 보기 모드 진입

### 설정
- **PIN 변경** — 현재 PIN 확인 → 새 PIN → 재확인 3단계
- **언어** — 한국어 / English / 시스템 기본 (런타임 전환)
- **슬라이드쇼** — ON/OFF + 간격 설정 (3/5/10/15/30초)
  - 사진: 설정 간격 후 자동 넘김
  - 동영상: 재생 완료 후 자동 넘김
- **앱 정보** — 사용법 안내
- **오픈소스 라이선스** — 사용 라이브러리 목록
- **앱 버전** 표시

---

## 기술 스택

| 구분 | 사용 기술 |
|------|----------|
| 언어 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 영상 재생 | Media3 ExoPlayer |
| 이미지 로딩 | Coil (동영상 썸네일 포함) |
| 데이터 저장 | DataStore Preferences |
| 직렬화 | Kotlinx Serialization |
| 네비게이션 | Navigation Compose |
| 다국어 | AppCompat + localeConfig |
| 최소 SDK | API 24 (Android 7.0) |
| 타겟 SDK | API 35 (Android 15) |

---

## 프로젝트 구조

```
app/src/main/java/com/babygallery/
├── MainActivity.kt                    # 진입점, 몰입모드, 언어 적용, Coil 초기화
├── data/
│   ├── Folder.kt                      # 폴더 데이터 클래스 (@Serializable)
│   └── MediaPreferences.kt            # DataStore 기반 영구 저장소
├── navigation/
│   └── NavGraph.kt                    # 화면 라우팅 (6개 화면)
├── viewmodel/
│   └── GalleryViewModel.kt            # 중앙 상태 관리 (폴더, 미디어, 설정)
└── ui/
    ├── screen/
    │   ├── SetupScreen.kt             # 사진 관리 (폴더 칩, 그리드, FAB)
    │   ├── MediaPickerScreen.kt       # 기기 갤러리에서 사진 선택
    │   ├── BabyViewScreen.kt          # 아기 보기 모드 (잠금, 슬라이드쇼)
    │   ├── SettingsScreen.kt          # 설정 (PIN, 언어, 슬라이드쇼)
    │   ├── AppInfoScreen.kt           # 앱 정보
    │   └── OssLicensesScreen.kt       # 오픈소스 라이선스
    ├── component/
    │   ├── MediaViewer.kt             # 사진 뷰어 (핀치줌, 더블탭, 팬)
    │   ├── VideoPlayer.kt             # 동영상 재생 (ExoPlayer)
    │   ├── MediaThumbnail.kt          # 썸네일 (번호배지, X삭제)
    │   └── PinUnlockDialog.kt         # PIN 입력 다이얼로그
    └── theme/
        ├── Color.kt
        └── Theme.kt
```

---

## 빌드 방법

### Android Studio
프로젝트를 열고 Run 버튼으로 빌드/실행

### CLI
```bash
# 디버그 APK 빌드
./gradlew assembleDebug

# 릴리스 APK 빌드 (서명 필요)
./gradlew assembleRelease

# 기기에 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 화면 흐름

```
앱 실행
  ├─ 등록된 사진 없음 → [사진 관리] → + 버튼 → [갤러리 선택]
  └─ 등록된 사진 있음 → [아기 보기 모드]
                              │
                         3초 길게 누르기
                              │
                        PIN 입력 (4자리)
                              │
                         [사진 관리]
                          ├─ 사진 추가/삭제
                          ├─ 폴더 관리 (추가/이름변경/삭제)
                          ├─ ⚙️ 설정 (PIN, 언어, 슬라이드쇼)
                          └─ "아기에게 보여주기" 버튼
                              │
                         [아기 보기 모드]
```

---

## 권한

| 권한 | 용도 | 대상 |
|------|------|------|
| `READ_MEDIA_IMAGES` | 기기 사진 목록 조회 | Android 13+ |
| `READ_MEDIA_VIDEO` | 기기 동영상 목록 조회 | Android 13+ |
| `READ_EXTERNAL_STORAGE` | 기기 미디어 조회 | Android 12 이하 |

---

## 성능 최적화

- **스크롤 감지**: 빠른 스크롤 중에는 미로드 이미지의 AsyncImage를 스킵하여 I/O 제거
- **로드 캐시**: 이미 로드된 이미지는 스크롤 중에도 Coil 메모리 캐시에서 즉시 표시
- **썸네일 최적화**: `Size(256,256)` + `allowRgb565(true)` — 메모리 사용량 절반
- **비디오 플래그 사전 계산**: `contentResolver.getType()`을 IO 스레드에서 증분 캐싱
- **Coil 메모리 캐시**: 앱 메모리의 50% 할당
- **ExoPlayer**: 보이는 페이지에서만 prepare, 안 보이면 즉시 해제

---

## 다국어 지원

- **한국어** (`values-ko/strings.xml`)
- **English** (`values/strings.xml`)
- 시스템 기본 언어 자동 적용
- 설정에서 런타임 언어 전환 가능
