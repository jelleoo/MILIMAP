# 찜 화면 / 홈 DB 카테고리 반영

기존 #252 / `feature/figma-social-mvp` 승인 후속. 이전 미커밋 변경은 보존했고 신규 commit/push/PR/merge는 하지 않았다. 시작 때 `origin/dev`는 `db282c8`로 확인했다.

## 구현

- `ui/social/FigmaSavedScreen.kt`, `FigmaSavedCard.kt`, `SavedPresentation.kt`: Figma56:5453의 header·제보·분할 메뉴·방문 전 안내·수량/정렬·찜 카드·하단 CTA. 실제 찜 ID/업소/출처/거리/조건/상태만 사용한다.
- `ExpandedMiliSpotRoot.kt`: SAVED 경로를 새 화면과64dp 원본 nav에 연결. 기존 서버/기기 계정 구분, 찜 해제, 상세, 로그인, 제보, 관리자 callback 유지. 서버 경로는 전체 혜택과 서버 찜 ID를 대조하고, 기존 기기 경로는 `core.savedBenefits`를 그대로 사용한다. 지도 검색/업종/구/bounds로 찜을 숨기지 않는다.
- `FigmaMapScreen.kt`: 공통 header의 프로필 표시를 선택 가능하게 확장(default=true). 찜은 원본처럼 지역·알림만 사용하고 기존 지도/홈/혜택찾기의 동작은 유지한다.
- `HomeSections.kt`: 음식/카페/병원/미용·뷰티/문화·여가/숙박/기타 및 기존 전체 필터의8개 타일. 표시명과 callback이 같은 DB 키다. 종료되지 않은 등록 DB 전체 기준 수량을 사용하고 ‘전체’는 합계다. 실제 추가 DB 키는 누락시키지 않는다. 원본에만 있던 놀이공원/교통·복지를 현재 DB에 있는 업종처럼 표시하지 않는다.
- `strings.xml`, 원본 PNG12개, 표시 로직/화면/실행 테스트 및 문서 추가.

이번 후속에서 Room schema/DB·인증 방식·서버·계약·수집/좌표·시드·동기화 정책·외부 dependency는 변경하지 않았다. 작업 트리의 이전 단계 변경과 구분해야 한다.

## 실제 기능과 원본 시안 차이

- 저장 시각이 UiState에 없어 최근 찜 순 대신 거리/이름 정렬. 거리 기준은 현재 위치가 있으면 현재 위치, 없으면 선택한 중심점이다.
- 기존 지도에 찜 전용 필터가 없어 ‘모든 찜 핀을 한번에 표시’로 오인시키지 않고 일반 지도 탐색 CTA로 연결한다.
- 운영팀 등록은 기존 권한이 있는 관리자 경로만 연결. 일반 사용자는 권한 안내와 기존 제보 경로 사용.
- 좌표 없는 찜도 목록/상세/해제/제보 유지. 전달받은 종료 업소도 표시 단계에서 추가 제거하지 않는다. 상세 캐시가 없는 찜 ID는 삭제하지 않으며 전체 찜 수에 포함하고 누락 안내를 표시한다. 기기 계정의 기존 종료 업소 제외 정책은 변경하지 않았다.
- 가상 역 출구·거리·할인·현재성·군인 인증·찜 업소/개수를 생성하지 않는다. 로그인 전/빈 목록/로딩/캐시 누락은 구분한다.

원본 node·정적 자산 슬롯/비율은 [디자인 연결 문서](../design/figma-saved-home-categories.md). PNG12개 모두 비어 있지 않으며 합계4,769바이트. 원본 슬롯 가로·세로를 각각 지정하고 임시 Figma URL은 앱에서 참조하지 않는다. 공통 header/nav는 기존 자산/컴포넌트를 재사용한다.

## 검증

Java17 / Android API34 / `RestStop_API34` 읽기 전용 임시 세션. 기존 userdata 초기화 없이 `install -r`. 가상 기기가 연결되어 있지 않아 기존 AVD를 새로 켰고 시작 인자로390×844 framebuffer/SwiftShader/메모리2560MB/2core를 사용했다. 실제 `wm size` physical390×844 확인. 영구 AVD 설정은 수정하지 않았다. 사용자 PC 메모리 여유가 적어 빌드 프로세스를 종료한 뒤 화면 검사했다.

| 검사 | 결과 |
| --- | --- |
| assembleDebug / assembleDebugAndroidTest | PASS |
| lintDebug | PASS,0 errors /39 warnings /2 hints; 검사 비활성화/baseline 추가 없음 |
| directMvpUnitTests | PASS,36개 클래스/199개 테스트(기존192 + 홈3 + 찜4) |
| 기본 testDebugUnitTest | 기존 전체 클래스 로드/실행 실패 재현, ExampleUnitTest 포함. 같은 컴파일된 JUnit4를 별도 실행한 위 결과와 구분. 기본 task를 통과로 기록하지 않음 |
| FigmaSavedScreenTest | PASS7개: 게스트 로그인, 실제 전달 목록의 상세/해제, 좌표 없는 행/제보/관리자 차단, 정렬, 빈 목록/관리자 callback, 캐시 누락 수, 로딩/0개 구분 |
| FigmaHomeScreenTest | PASS5개: 기존4개 + 실제 DB 카테고리명/기타·전체 callback |
| FigmaMapScreenTest / FigmaCatalogScreenTest | PASS 각각4개 |
| ExpandedFlowTest / DiscoverScreenTest | PASS 각각1개 |
| BenefitMigrationTest | PASS4개, 기존 계정/찜/시드/혜택 보존 회귀 |
| RuntimeSmokeTest | PASS1개, 실제 데이터·모의 위치·네이티브 제스처/나침반·상세·게스트 찜·가입 폼·새 찜 로그인/제보·홈 기타/전체 실제 필터 이동·혜택찾기 검색 |
| 최종 기기 묶음 | OK (27 tests),70.86초 |
| git diff --check | PASS |

첫 설치의 빈 Room emission이 seed 설치보다 먼저 도착하는 시점, 게스트 안내 Snackbar가 남아 있는 시점, GPS 수신 뒤 지도 검색이 아직 pending인 시점, 계정 화면의 버튼이 busy로 비활성인 시점에 기존 실행 검사가 먼저 클릭/판정해 중간 묶음이 실패했다. 실제 로드/검색 완료·알림 종료·버튼 활성 조건으로 테스트를 보완했다. 테스트/assertion을 삭제하거나 API/지도 데이터를 가짜로 대체하지 않았다. 제품의 저장/인증/위치 정책은 변경하지 않았다.

마지막 전체 실행 관측은 등록1,334 / 좌표 값 보유998 / 서울 시청 모의 위치의 범위 검색7 / 성수 검색143. 이 실행의 실제 DB·검색 조건 값이며 최신 전체 데이터 감사나 좌표 POI 검증 결과로 확대하지 않는다. 기존 ‘7곳’ 범위/데이터 이슈는 이번 변경에서 보류 상태다.

## 실행 및 시각 확인

최종 검사 후 일반 앱 cold 실행 `Status: ok`,2,850ms. Native 지도 타일/마커 정상 표시를 확인했다. 실제 홈 카테고리와 찜 화면의 최종 캡처를 작업공간 `outputs/milispot-saved-ui/`에 저장한다.

- `instrumentation.txt`, `runtime-smoke.json`: 최종27개 및 실행 흐름 근거.
- `runtime-home-categories.png`, `runtime-saved.png`: 실제 앱 window 캡처. 기기 전체 캡처와 구분.
- `saved-ui-fixture.png`: 메모리에만 넣은 가상 검증 업소2개로 찜 카드 레이아웃/해제를 검사한 그림. 실제 사용자 찜이나 운영 DB가 아니다.
- `home-categories-final.png`: 실제 기기 전체 홈/카테고리 화면.
- `saved-final.png`: 실제 기기 전체 찜 화면(로그인 전). Native 계층에서 보관함 제목/로그인 버튼/찜 탭을 확인하고 해당 화면을 열어 두었다. 실제 계정이나 가상 찜 데이터를 운영 DB에 만들지 않았다.
- 홈 최종 화면에서 원래 DB 명칭7개와 전체 타일, 실제 등록 수262/74/435/68/78/20/397 및 합계1,334를 확인했다. 전체 수치는 이 실행의 데이터 기준이며 고정 상수가 아니다. 홈·찜 캡처에 시스템 오류창이나 카테고리를 가리는 일시적 알림이 없음을 확인했다.

## 미검증 / 남은 범위

실서버 계정 생성·로그인 제출·두 기기 찜 동기화·실제 제보 제출·관리자 저장/삭제·실기기 GPS·외부 전화/Naver 앱 실행·장기 성능은 이번 UI 확인 밖이다. 새 찜 UI의 해제/권한 처리는 in-memory fixture와 기존 로직/Room 회귀 및 게스트 실행 경로를 확인했다. 다른 화면 전체의 Figma 일치/기본 테스트 실행기 문제 해결을 주장하지 않는다.
