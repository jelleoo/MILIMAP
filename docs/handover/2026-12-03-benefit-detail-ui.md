# 혜택 상세 + Wanted Sans

Issue #252 / 기존 `feature/figma-social-mvp`, HEAD3ef32e9 작업의 후속. 최신 `origin/dev`1871cb35129171fe5aabeac23976ab2faa55030a를 fetch해 변경 목록을 확인했다. 새 변경은 data/seed/ops이며 UI 직접 수정 경로와 겹치지 않는다. 현재 작업 폴더의 미커밋 공유 MVP 및 이전 화면 변경을 보존하고 임의 rebase/merge/commit/push하지 않았다.

## 변경 파일과 경계

- 신규 `ui/social/FigmaBenefitDetail.kt`, `DetailInformationCards.kt`, `DetailReviewSection.kt`: 원본56:5220 상세 구성, 실제 데이터/빈 상태, 고정 하단 동작.
- 기존 `ExpandedMiliSpotRoot.kt`: 상세 연결/중복 top bar 제외, 뒤로/찜/전화/외부 지도/후기/제보/운영팀 사진 업로드 보존. 실제 공유 선택창과 기존 Naver SDK mini map 연결.
- 기존 `ExpandedComponents.kt`: `StoreImage` shape 선택 인자만 추가, 기존 기본값 유지.
- `AppTheme.kt`,커스텀 BasicTextField가 있는 Map/Home/Catalog/AccountForm/기존 MilitaryBenefitApp5곳: 사용자 선택 Wanted Sans. 다른 화면의 구조·동작·카테고리 정의를 변경하지 않는다.
- `res/font` 원본TTF5개/라이선스, `drawable-nodpi/detail_figma_*.png`19개,문자열, `FigmaBenefitDetailTest`, `DetailPresentationTest`,기존 RuntimeSmokeTest의 찜 문자 탐색을 동일 기능의 새 태그로 갱신.

기존 계정/찜/Room/Repository/ViewModel/API 계약/서버/정본/시드/동기화 정책 변경 없음. 실제 계정·후기·제보·사진을 서버에 생성하지 않는다.

## 원본과 의미

원본 사진과 지도 bitmap은 사용하지 않고 실제 URL 또는 명시적 placeholder/실제 SDK만 표시. 할인·영업시간·제휴 연수·무료 추가 혜택·신분 인증·가짜 후기·가짜 찜 수를 생성하지 않는다. 대상/인증 방법/조건/출처/최근 확인/상태는 원본 DB 필드를 사용하고 미확인은 미확인으로 표시한다. 거리 표시는 좌표 쌍이 유효하고 현재 위치가 있을 때만 직선거리로 계산한다. 외부 지도는 기존place/search fallback으로 ‘네이버 지도에서 보기’이며 경로 안내/업체 상세ID를 추측하지 않는다.

정적 자산과 공식 글꼴 버전/원본 해시는 [디자인 연결 문서](../design/figma-benefit-detail.md). TTF5개 및 OFL 전문은 공식 tree의 blob SHA와 모두 일치. 글꼴 파일은 수정/subset하지 않았다. SDK/시스템 글꼴이나 새 의존성은 변경하지 않는다.

## 검증 결과

- 첫 빌드: assembleDebug/assembleDebugAndroidTest/lintDebug PASS, direct JUnit37클래스203개 PASS.
- 기본 testDebugUnitTest는 기존 전체 ClassNotFoundException 재현(ExampleUnitTest 포함). 같은 컴파일된 테스트의 위 별도 실행 결과와 구분. 첫 묶음의 전체 exit1은 기본 실행기 때문이며 기본 task 통과라고 기록하지 않는다.
- 평점 cache 미확인을 ‘없음’으로 단정하지 않도록 문구를 보완하고, 좌표/키 누락 시 fallback 카드의 메시지와 CTA가 겹치지 않게 수정한 최종 재검증도 PASS. assembleDebug/assembleDebugAndroidTest/directMvpUnitTests/lintDebug 묶음 BUILD SUCCESSFUL,4분35초. 단위 테스트37클래스203개. lint0 errors/39 warnings/2 hints. 검사 비활성화나 baseline 추가 없음.
- 실제 화면 검수에서 찜 미선택/선택 표시를 보완했다. 미선택은 기존 회색 윤곽 하트, 선택은 원본 빨간 채움 PNG이며 접근성 selected 상태도 함께 갱신한다. 즉시 저장 상태 변경 테스트에 미선택/선택 단언을 추가했다.
- 위 마지막 보완 후 `assembleDebug assembleDebugAndroidTest directMvpUnitTests lintDebug`를 다시 실행해 BUILD SUCCESSFUL(5분6초). direct JUnit37클래스203개 PASS, lint0 errors/39 warnings/2 hints. 기본 실행기의 기존 오류는 위와 같으며 해결됐다고 주장하지 않는다.
- Android 최종 앱에서 새 상세/글꼴9개와 기존36개, 총45개 기기 테스트 PASS(`OK (45 tests)`,205.561초). 화면/검색/현재 위치 복귀/지도 pinch/compass/찜 guest 로그인/제보/DB migration 포함. 현재 실행의 runtime-smoke 결과 PASS,1018개 중 좌표998개,현재 공개 서울시청 테스트 좌표의 주변7개/마커7개. 기존 검색 범위와 seed를 변경한 것이 아니다.
- 마지막 검사에 사용한 최종 APK는119,897,572바이트. 키/비밀번호/개인 환경 파일을 산출물에 복사하지 않았다.

## 실제 화면 확인과 실행

- 기존 RestStop_API34를 `-read-only -no-snapshot-load -no-snapshot-save -skin 390x844`로 실행. 기존 AVD 초기화나 설정 변경 없이 작업용 가상 기기만 사용했다. 빌드와 기기 검사의 메모리 부담을 분리했다.
- 최종 앱을 다시 설치하고 실제 DB의 ‘세란안경’ 상세를 열어 Wanted Sans,회색 미선택 하트,혜택/대상/인증/전화/출처/최근 확인,사진 없음 안내,고정 하단 버튼을 확인했다. 실제 Naver SDK 미니 지도 타일/업소 마커/NAVER 로고가 표시되고 CTA와 겹쳐 로고가 가려지지 않는다.
- 후기 없음 안내/후기 쓰기/전체 후기/제보 노출까지 확인하고 상세 첫 화면으로 되돌렸다. 앱을 가상 기기에 실행한 채로 남겨둔다. 실제 이용 가능 여부나 업소 데이터 최신성을 UI 검증으로 보장하지 않는다.
- 실제 캡처(상위 작업 폴더 기준): `outputs/milispot-detail-ui/detail-native-top.png`, `detail-native-location.png`, `detail-native-reviews.png`. 기기 검사 원문 `instrumentation.txt`,현재 실행 보고서 `runtime-smoke.json`도 같은 폴더에 있다. `detail-ui-fixture.png`는 가상의 테스트용 업소이며 실제 업소 자료와 구분한다.
- 첫 실행 묶음에서는 기존 환경의 System UI 일시 정지가 관측되어 검사용 기기에서 Wait로 해제됐다. 마지막205.561초 실행에는 해당 기록이 없었고,수동 최종 확인에도 오류 팝업이 없었다. 환경 자체를 고쳤다고 주장하지 않는다.

커밋/푸시/PR/병합은 수행하지 않았다. 기존 미커밋 공유 MVP와 이전 화면 변경을 유지했다.

## 미검증 범위

실서버 가입/로그인 제출·두 기기 동기화·사진 업로드·실제 전화/외부 앱 선택·공유 메시지 발송·실기기 GPS·장기 성능은 UI fixture/가상 기기 검사로 통과라고 주장하지 않는다. 이전에 가상 기기 System UI 일시 정지가 관측된 환경이므로 이를 앱 UI 구현 완료와 분리한다.
