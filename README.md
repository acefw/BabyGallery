# 아기 갤러리 (Baby Gallery)

아기가 폰으로 사진/동영상을 안전하게 볼 수 있도록 만든 안드로이드 앱입니다.

기본 갤러리 앱은 기능이 너무 많아서 아기가 만지다 보면 앱이 꺼지거나, 삭제하거나, 다른 앱으로 넘어가는 문제가 있습니다.
이 앱은 **부모가 선택한 사진/동영상만** 보여주고, 아기가 실수로 빠져나갈 수 없게 잠금 기능을 제공합니다.

---

## 주요 기능

### 아기 보기 모드
- **좌우 스와이프**로 사진/동영상 넘기기
- **뒤로가기 버튼 차단** — 아기가 눌러도 앱이 안 꺼짐
- **전체화면** (상태바, 네비게이션바 숨김)
- 동영상은 **썸네일 + 재생 버튼** 방식 (자동재생 없음, 탭해서 재생)
- **3초 길게 누르기 + PIN 번호 입력**으로만 설정 화면 진입 가능

### 부모 설정 화면
- 기기의 모든 사진/동영상에서 보여줄 항목 선택
- **이미 등록된 사진은 초록색 "등록됨" 표시**로 구분
- **길게 눌러 드래그**하면 여러 장 한번에 선택/해제
- 사진 **생성일 기준 최신순** 정렬
- 개별 사진/동영상 삭제 (X 버튼)
- 번호 배지로 등록 순서 확인

### PIN 잠금
- 기본 PIN: `1234`
- 설정 화면 상단 🔒 아이콘으로 PIN 변경
- 변경 시 현재 PIN 확인 → 새 PIN 입력 → 새 PIN 재확인 3단계

---

## 기술 스택

| 구분 | 사용 기술 |
|------|----------|
| 언어 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 영상 재생 | Media3 ExoPlayer |
| 이미지 로딩 | Coil (동영상 썸네일 포함) |
| 데이터 저장 | DataStore Preferences |
| 네비게이션 | Navigation Compose |
| 최소 SDK | API 24 (Android 7.0) |

---

## 프로젝트 구조

```
app/src/main/java/com/babygallery/
├── MainActivity.kt              # 진입점, 몰입 모드(전체화면) 설정
├── data/
│   └── MediaPreferences.kt      # DataStore 기반 미디어 URI, PIN 저장
├── navigation/
│   └── NavGraph.kt              # 화면 라우팅 (설정 → 선택 → 아기보기)
├── viewmodel/
│   └── GalleryViewModel.kt      # 미디어 목록 관리, PIN, 생성일 정렬
├── ui/
│   ├── screen/
│   │   ├── SetupScreen.kt       # 부모 설정 화면 (미디어 관리, PIN 변경)
│   │   ├── MediaPickerScreen.kt # 커스텀 갤러리 선택 화면
│   │   └── BabyViewScreen.kt    # 아기 보기 모드 (잠금 + 스와이프)
│   ├── component/
│   │   ├── MediaViewer.kt       # 전체화면 사진 뷰어
│   │   ├── VideoPlayer.kt       # 동영상 재생 (썸네일 + 재생 버튼)
│   │   ├── MediaThumbnail.kt    # 썸네일 (번호 배지, 삭제 버튼)
│   │   └── PinUnlockDialog.kt   # PIN 입력 다이얼로그
│   └── theme/
│       ├── Color.kt             # 앱 색상 정의
│       └── Theme.kt             # Material 3 테마
```

---

## 빌드 방법

### Android Studio
프로젝트를 열고 Run 버튼으로 빌드/실행

### CLI
```bash
# SDK 경로 설정
export ANDROID_HOME=$HOME/Library/Android/sdk

# 디버그 APK 빌드
./gradlew assembleDebug

# 기기에 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 화면 흐름

```
앱 실행
  ├─ 등록된 사진 없음 → [설정 화면] → + 버튼 → [갤러리 선택]
  └─ 등록된 사진 있음 → [아기 보기 모드]
                              │
                         3초 길게 누르기
                              │
                        PIN 입력 (4자리)
                              │
                         [설정 화면]
                          ├─ 사진 추가/삭제
                          ├─ PIN 변경 (🔒)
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
