# 지도 화면 Figma UI 반영 · 2026-11-26

## 범위와 상태

사용자 승인: 기존 기능을 유지하고 합의한 Figma 디자인을 지도 화면부터 반영한 뒤 테스트·앱 실행.

- 작업 브랜치: `feature/figma-social-mvp`, 이슈 #252. 기존 미커밋 공유 MVP 작업을 유지하고 그 위에서 지도 UI를 연결함.
- 새 커밋/푸시/PR/머지 없음. canonical/seed/서버 스키마/기존 계정·찜 데이터 변경 없음.
- 이번 구현은 지도 화면에 한정. 홈·상세·가입 등 나머지 화면의 원본 Figma 일치를 완료했다고 주장하지 않음.
- 원본 노드/정적 아이콘 목록과 의도적 데이터 차이: [디자인 연결 문서](../design/2026-11-26-map-ui-assets.md).

## 반영 내용

- 지역 선택 헤더, 검색 pill, 실제 개수/탐색 범위, 업종·나라사랑가게 출처 필터, 거리/명시 할인율 정렬.
- 기존 Naver SDK 타일/위치/검색/카메라·라이프사이클 유지. 확대·축소와 북쪽 복귀 버튼 추가.
- 실제 이름·혜택에 기반한 capsule 마커 및 선택 강조. 원본의 HOT는 실제 선택 상태인 ‘선택’으로 대체. 마커 아이콘 캐시는160개, 기존 마커 제한300 유지.
- 하단 업소 카드의 출처/거리/혜택/조건/사진, 전화/네이버 지도/상세/찜 연결. 사진이 없으면 준비 중, 미확인 할인 수치는 생성하지 않음.
- 목록 sheet에서 좌표 없는 업소도 접근 가능. 위치 헤더에서 지역/서울 구별 필터와 기존 데이터 새로고침에 접근.
- 지도 탭 흰색64dp 하단 5탭, 흰색 상태바. API 동기화 안내 문구는 새 지도 화면에 표시하지 않음.
- 화면이 좁거나 키보드로 높이가 줄면 카드를 작은 형태로 표시. 빈 결과에서 지역·업종·검색·출처 필터 초기화 가능.

주요 파일: `FigmaMapScreen.kt`, `FigmaMapBenefitCard.kt`, `MapPresentation.kt`, `FigmaMarkerIcon.kt`, `NaverMapPanel.kt`, `BenefitMapItem.kt`, `MarkerSetSignature.kt`, `ExpandedMiliSpotRoot.kt`.

## 최종 검증

Java17, Android API34 `RestStop_API34` 읽기 전용 임시 가상 기기. 최종 debug APK와 테스트 APK를 `install -r`로 설치. 원본 AVD/앱 사용자 데이터 삭제 없음.

| 검사 | 최종 결과 |
| --- | --- |
| assembleDebug / assembleDebugAndroidTest | PASS |
| lintDebug | PASS, 0 errors / 36 warnings / 2 hints. 검사 끄기나 신규 baseline으로 숨기지 않음 |
| directMvpUnitTests | PASS, 33개 클래스 / 186개 테스트 |
| 표준 testDebugUnitTest | 기존 테스트 클래스 로드/실행 실패 재현, ExampleUnitTest도 실행 실패. 이 task를 통과로 기록하지 않음 |
| RuntimeSmokeTest | PASS, 1개 / 33.107초 |
| FigmaMapScreenTest | PASS, 3개: 검색·지도 조작·카드, 지역 선택, 빈 결과 |
| ExpandedFlowTest | PASS, 1개: 지도 우선 및 별도 홈/혜택/찜/계정/가입 폼 이동 |
| DiscoverScreenTest | PASS, 1개: 기존 지도 화면 경로 보존 |
| BenefitMigrationTest | PASS, 4개: v1→2→3→4 및 v4→5 계정·찜·혜택·시드 상태 보존 |
| 추가9개 기기 테스트 묶음 | OK (9 tests), 40.433초. 위 Runtime과 합쳐10개 PASS |
| git diff --check | PASS |

표준 실행기 문제와 앱 로직 실패를 혼동하지 않기 위해 기존 `verification/direct-junit.init.gradle`의 별도 JUnit 실행을 사용. 처음 새 정렬 테스트에서 미확인 항목의 동률 이름순 기대값을 잘못 적은1건은 테스트 기대값을 수정했으며, 최종186개 모두 통과. 최초 lint의 Activity Context cast는 LocalActivity로 수정해 실제 오류를 해결함.

## 실제 앱 관측

- 서울 시청 **모의 GPS** 약37.5665 /126.9780 사용. 사용자의 실제 위치가 아님.
- 실제 앱 DB/API 캐시의 혜택1,334개, 좌표 값 보유998개. 테스트 시 지도 범위 주변 목록7개/마커 대상7개.
- 현재 위치 복귀와 Native 지도 확대·축소, `성수` 검색143개, 현재 위치로 검색 해제, 카페 필터와 위치 버튼의 카테고리 유지 확인.
- 실제 업소 상세 진입, 비로그인 찜→로그인 안내, 가입 폼 표시 및 다른 탭 왕복 확인. 실제 가입·로그인 제출·후기/사진 게시·신고·운영팀 서버 변경은 하지 않음.
- 추가 수동 확인: 실제 `파고다어학원 종로` 마커를 눌러 강조 마커와 해당 카드가 함께 변경됨. 지도 드래그 뒤 ‘이 지역 재검색’ 버튼 표시 확인.
- Naver 실제 타일/도로·지명/위치/마커·로고 표시를 기기 전체 캡처로 확인. Compose 자체 캡처의 OpenGL 지도 검은 영역은 최종 지도 판정에 사용하지 않음.
- 전화·Naver 외부 앱 실제 실행, 실기기 GPS, 권한 거부/위치 꺼짐, 실계정 서버 동기화는 이번 기기 시나리오의 실행 범위 밖. 기존 연결 함수와 URL 단위 테스트는 유지됨.

## 실행·캡처

테스트 후 앱을 `emulator-5554`에서 다시 실행. 선택 마커·카드가 보이는 지도 화면을 열어 둠. 현재 지도는 모의 위치에서 일부 드래그한 상태이며 현재 위치 버튼으로 복귀 가능.

로컬 캡처 폴더: `outputs/milispot-runtime-test-20261126` (저장소 밖 작업공간).

- `map-final.png`: 최종 앱 기본 지도 화면.
- `marker-selected.png`: 실제 마커 선택으로 카드 변경 확인.
- `map-selected-final.png`: 선택/재검색 버튼까지 보이는 최종 실제 화면.
- `runtime-smoke.json`: 이번 실행 PASS 결과와 관측 수치.

Android Studio에서는 이 작업 폴더의 `apps/android`를 열어야 한다. 다른 기존 worktree를 실행하면 그 폴더의 이전 코드가 기기에 다시 설치될 수 있다.
