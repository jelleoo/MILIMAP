# 마이밀리 Figma UI 후속

Issue #252 / `feature/figma-social-mvp`, 기준 HEAD `3ef32e9`. 작업 전 최신 dev `db282c8b82dbad13970ee240944676743bc48f2f`와 활성 Issue 예약을 확인했다. 기존의 미커밋 공유 MVP/지도/홈/목록/찜 변경을 보존했다. 커밋·push·PR·merge는 이번 요청 범위가 아니다.

## 이번 변경

- `FigmaAccountScreen.kt`: 마이밀리 프로필/활동 요약/메뉴, 비로그인 분기, 준비 중 안내, 기존 기기 계정 진입. 지역 header는 기존 관심 지역 설정으로 연결하고 알림은 기존 알림함을 사용한다.
- `FigmaAccountCard.kt`: 원본 프로필 카드, 실제 표시 이름·이메일·전역일. 군인 인증/쿠폰은 미연동 안내만 제공한다.
- `FigmaAccountForm.kt`: 원본 로그인 가치 카드/입력/버튼/가입 전환. 기존 제출 콜백·군 신분 선택·동의/미설정/busy 방어·비밀번호 마스킹/비저장 상태를 유지한다.
- `ExpandedMiliSpotRoot.kt`: 새 계정 화면에 기존 경로/콜백 연결. 계정 탭도 기존 원본 64dp 공통 nav를 사용하고 중복 top bar는 제거한다. 서버 관리자 경로에 서버 권한 검사를 유지한다.
- `SharedScreens.kt`: 대체한 이전 계정 UI만 제거. 후기/제보/설정/알림 화면 및 동작은 그대로 유지한다.
- `strings.xml`, 원본 PNG7개, `FigmaAccountScreenTest.kt`, 디자인 연결 문서/본 인계.

DB/schema/Repository/ViewModel/서버 API·인증 방식/seed/동기화/외부 의존성을 변경하지 않았다. 카테고리 공통화 및 다른 화면 재디자인도 하지 않았다. 실제 외부 서버에 테스트 계정·리뷰·제보를 생성하지 않는다.

원본/정적 자산 슬롯은 [디자인 연결 문서](../design/figma-account-ui.md). PNG7개 합계3,596바이트이며 모두 정상 이미지이고 비어 있지 않다. 원본 프로필3개 자산과 공통 header/nav는 기존 자산을 재사용한다. 임시 Figma URL 런타임 참조 없음.

## 검증

Java17 / Android API34 읽기 전용 임시 AVD. 기존 userdata/설정을 초기화하지 않고 `install -r`로 검사한다.

| 검사 | 결과 |
| --- | --- |
| assembleDebug / assembleDebugAndroidTest | PASS |
| lintDebug | PASS,0 errors /39 warnings /2 hints. 검사 비활성화나 baseline 추가 없음 |
| directMvpUnitTests | PASS,36클래스199개 JUnit4 |
| 기본 testDebugUnitTest | FAIL. 기존과 같은 전체 클래스 ClassNotFoundException, ExampleUnitTest 포함. 위 별도 실행 결과와 구분 |
| FigmaAccountScreenTest | PASS9개. 프로필/실제 활동 수·진입 경로, 기기/서버 관리자 분리, 미연동 안내, 마스킹/비밀번호 비우기, 가입 동의/신분 선택/콜백 순서, 서버 미설정, busy 중복 방지, 전역일/설정/새로고침/로그아웃/알림 콜백 |
| 기존 Android 화면/기기 회귀 | PASS. 지도4/혜택찾기4/홈5/찜7/탭·가입 흐름1/기존 탐색1/Room migration4/실제 실행 흐름1 |
| 최종 기기 묶음 | 36 tests,0 failed,0 ignored. 단일 TestRunner PID5064의 started36/finished36 및 마이밀리9개를 원본 로그에서 확인 |
| git diff --check | PASS |

첫 빌드 도중 도구 연결이 끊겨 완료를 확인하지 못했고, 해당 프로세스가 종료된 것을 확인한 뒤 재검증했다. 최종 Gradle 묶음은 기본 testDebugUnitTest 때문에 실패 상태지만 assembleDebug/assembleDebugAndroidTest/lintDebug/directMvpUnitTests는 각각 통과했다. 기본 실행기나 Gradle/SDK/dependency 설정을 임의 변경하지 않았다.

## 기기 실행 및 시각 확인

기존 `RestStop_API34`를 읽기 전용/스냅샷 미사용/SwiftShader/메모리2560MB/2core/390×844 framebuffer로 켰다. `wm size` physical390×844를 확인했고 AVD 영구 설정이나 사용자 데이터는 초기화하지 않았다. 빌드 종료 후 Gradle daemon을 정리하고 설치/검사를 순서대로 수행했다.

검증 보조 Node 프로그램의 주기적 GPS 프로세스 생성이 중간에 `spawn UNKNOWN`으로 종료됐지만 기기 instrumentation은 별개로 계속 실행됐다. 겹쳐 새 검사를 시작하지 않고 기존 기기 검사 종료를 기다렸으며, 단일 PID5064의 원본 TestRunner 로그에서36개 시작/종료와 실패0/무시0을 확인했다. `recover-verification.mjs`는 이 조건과 현재 실행 결과 JSON을 모두 검증한 뒤 산출물을 회수한다. 원래 보조 프로그램도 GPS 프로세스 중첩 방지/오류 처리로 보완했다. 실패한 보조 프로그램의 stdout을 성공으로 위장하지 않는다.

RuntimeSmokeTest 결과 PASS: 지도 우선, 서울 시청 공개 모의 좌표 수신, 실제 SDK 확대·축소/나침반, 성수 검색, 현재위치 복귀 시 검색 초기화/카테고리 유지, 상세 선택·뒤로, 게스트 찜/가입, 찜 로그인/제보, 홈 기타/전체 필터, 혜택찾기 검색. 이 실행의 데이터 관측은 bundled1018 / 좌표 값 보유998 / 위치 범위7 / 성수 검색143이다. 기존 API·동기화나 지도 bounds 정책을 변경하지 않았고 이 값을 최신 전체 DB 감사로 확대하지 않는다.

일반 앱 cold 실행 `Status: ok`,3081ms. 최종 native 화면 확인 중 에뮬레이터의 **System UI isn't responding** 대화상자를1회 관측했다. 앱 종료 오류라고 단정하지 않았으며 `dumpsys activity lastanr`에는 부팅 후 기록 없음이 반환됐다. 관측한 대화상자의 Wait를 눌러 복구했고 데이터 초기화/앱 강제 종료/설정 우회는 하지 않았다. 이후 마이밀리 탭/로그인 폼/기기 계정 경로/원본 하단 메뉴를 native 계층과 전체 캡처로 확인했으며 최종 화면에는 시스템 오류창·키보드·Snackbar가 없다. 에뮬레이터 장기 안정성이 해결됐다는 주장은 하지 않는다.

작업공간 `outputs/milispot-account-ui/`:

- `instrumentation-device.txt`, `verification-summary.json`: 현재 기기36개 원본 로그/검증 요약.
- `runtime-smoke.json`: 현재 실제 앱 데이터와 흐름 검증.
- `account-ui-fixture.png`: **메모리의 가상 계정 상태**로 본 로그인 후 마이밀리. 실제 사용자 계정이나 운영 데이터가 아니다. 원본 카드/세 활동 요약/메뉴의 크기·간격·자산 배치를 비교했다.
- `runtime-account.png`, `runtime-signup.png`: 자동 검사 중 app-window 캡처. 게스트 찜 요청 Snackbar가 포함되어 최종 native 이미지와 구분한다.
- `account-final.png`: 일반 실행 앱의 실제390×844 전체 화면, 로그인 전 마이밀리. 최종적으로 이 탭을 열어두었다.
- `figma-login-reference.png`: 원본 비교용이며 앱 실행 자산으로 사용하지 않는다.

## 미검증 경계

실서버 로그인/가입 제출·두 기기 계정 동기화·실제 제보·후기 제출·관리자 쓰기/삭제·실기기 GPS·장기 성능은 UI 검증과 구분한다. 화면 fixture는 메모리의 가상 사용자 상태이며 운영 DB/계정을 생성한 것이 아니다. 기본 Gradle 테스트 실행기 오류와 가상 기기 시스템의 일시 정지 가능성은 남은 환경 위험이다.
