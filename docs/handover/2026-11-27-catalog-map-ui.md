# 지도 정리 초안 / Figma 혜택찾기 반영

기존 #252 / `feature/figma-social-mvp`의 승인된 후속 작업. 이전 미커밋 변경은 보존했다. 새 commit/push/PR/merge는 하지 않았다.

## 변경 범위

- `ui/map/FigmaMapScreen.kt`: 단일 행 검색, 범위/등록 수/전체 칩 수치 제거, 현재 위치 복귀48dp와 `목록`40dp를 오른쪽 아래로 분리. +/−/항상 표시되던 Compose 나침반 제거. 카드 미선택 상태와 기존 검색·지역·새로고침·재검색·목록·상세·찜 callback 유지.
- `ui/NaverMapPanel.kt`: SDK `CompassView`를 검색 UI 밖에 배치. 기본 나침반은 비활성화하고 별도 SDK 위젯의 자동 표시/숨김·북쪽 복귀 동작을 사용. `map` 연결은 생성 때1회, dispose 때 해제. 확대·축소 제스처/지도 정책/마커 제한은 유지. 카드가 없을 때 로고를 불필요하게 위로 올리지 않음.
- `ui/social/FigmaBenefitCatalog.kt`, `FigmaCatalogCard.kt`, `CatalogPresentation.kt`: Figma `56:4918`의 카테고리 탭·필터·안내·사진형 카드·하단 지도 CTA. 기존 검색을 한 줄 입력으로 유지. 기존 엔진의 검색 범위·카테고리 키를 사용하며, 탭 카운트만 동일 범위에서 카테고리 선택 전 계산. 계산은 기본 작업 스레드에서 수행.
- `ExpandedMiliSpotRoot.kt`: BENEFITS 경로와 기존 지역/알림/계정/현재 위치/지도/찜/상세 callback 연결, 공통56dp header·64dp nav. SAVED 경로의 이전 `BenefitCatalog`는 유지.
- 원본 정적 PNG12개, 표시/정렬/조건 순수 로직 테스트5개, 혜택찾기 화면 테스트4개, 기존 지도/실행 smoke 갱신.

이번 후속에서 DB schema/migration/서버/인증/수집/좌표/시드/검색 반경/의존성은 변경하지 않았다. 현재 작업 트리에 보이는 이전 단계의 해당 변경을 이번 UI 변경으로 오해하지 않아야 한다.

## 데이터와 원본의 차이

원본의 추천순·무료 제공 필터는 근거 없는 추론을 피하기 위해 실제 거리/이름/단일 할인율 정렬과 등록 상태 ‘이용 가능’으로 연결했다. 출처 필터는 기본 OFF. 실제 별점/사진이 없으면 원본의 예시 값을 생성하지 않는다. 고정3km CTA는 `지도로 범위 조정하기`이며 검색 정책을 바꾸지 않는다. 자세한 원본 node/아이콘 비율은 [대응 문서](../design/figma-catalog-map-ui.md).

7개 수치 문제는 이번 승인 범위에서 보류했다. 데이터/좌표를 보강하거나 팀원의 최신 데이터 산출물을 병합하지 않았다. 지도 위 숫자만 제거했으며 목록/혜택찾기의 실제 검색 결과 수는 유지한다.

## 빌드 / 검사

Java17, Gradle9.5, Android API34 `RestStop_API34`, 390×844 임시 읽기 전용 AVD 세션. `install -r`, 사용자 데이터 삭제 없음.

- 최종 배치 보정 후 `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug`: PASS, `BUILD SUCCESSFUL in 5m 14s`.
- 최종 `directMvpUnitTests`: PASS,35개 클래스/192개 테스트. 기존187개 + 새 표시 로직5개.
- `lintDebug`:0 errors /39 warnings /2 hints. 검사 비활성화·baseline 추가 없음.
- 기본 `testDebugUnitTest`: 기존 모든 클래스 로드/실행 실패 재현(`ExampleUnitTest` 포함). 위 별도 실행은 같은 컴파일된 JUnit4 테스트를 사용한 진단 대체 경로이며 기본 task를 통과로 기록하지 않는다.
- 첫19개 기기 테스트 실행은2개 실패: 샘플2개가 같은 할인 문구를 갖는 테스트 선택자 중복, 두 손가락 테스트의 시작/끝 인자 순서 오류. 샘플 구분 및 명명 인자로 수정했으며, 기능 테스트를 삭제/완화하지 않았다. 최종 묶음 결과는 아래에서 별도 기록한다.
- 두 번째 실행의 나침반 검사는 바깥 wrapper를 클릭/검사해 실패. SDK의 실제 클릭 가능한 아이콘과 그 숨김 상태로 검사 대상을 바로잡았다. 그 다음19개가115.884초에 통과하여 핀치·나침반 복귀·검색·상세·비로그인 찜 및 혜택찾기 검색을 확인했다.
- 실제 캡처에서 미선택 상태의 위치/목록 버튼 컨테이너가 내용 폭으로 줄어 중앙에 놓이는 문제를 발견. 전체 폭으로 수정하고, 미선택 테스트에 오른쪽 가장자리 배치 및 위치 버튼이 목록 위에 있는지 검사를 추가했다. 이 마지막 배치 보정까지 포함한 재검증 결과를 아래에 확정한다.

검증 근거: [Naver SDK UI/컨트롤](https://navermaps.github.io/android-map-sdk/guide-ko/4-1.html), [Android Compose 테스트 API](https://developer.android.com/reference/kotlin/androidx/compose/ui/test/package-summary). SDK 기본 컨트롤 위치 변경을 위해 내부 view/id를 건드리지 않고 공개 `CompassView.map` 연결을 사용했다.

## 최종 기기 실행 결과

최종 배치 보정 후 `OK (19 tests)`,146.834초.

- `FigmaMapScreenTest`4개: 이전 조작·상세, 지역 선택, 빈 결과 복구, 미선택 카드 없음/버튼 우측 배치/위치 버튼이 목록 위에 있는지 검사.
- `FigmaCatalogScreenTest`4개: 실제 혜택과 찜·상세, 출처/상태 필터·초기화, 검색/카테고리/안내, 정렬/빈 결과·지도 이동.
- `FigmaHomeScreenTest`4개, `ExpandedFlowTest`1개, `DiscoverScreenTest`1개: 기존 화면과 이동 유지.
- `BenefitMigrationTest`4개: 기존 혜택·계정·찜·시드 상태 보존 회귀.
- `RuntimeSmokeTest`1개: 실제 데이터/공개 모의 GPS, 두 손가락 확대·축소, 실제 SDK 나침반 아이콘 클릭→북쪽 복귀→아이콘 자동 숨김, 지역 검색, 현재 위치 복귀 시 검색 초기화/카테고리 보존, 명시적 카드 선택, 상세/뒤로, 비로그인 찜의 로그인 안내/가입 폼, 홈/찜/혜택찾기 검색/지도 탭.

이번 실행 관측값은 전체1,334 / 좌표 값 보유998 / 서울 시청 모의 위치의 범위 검색7 / 성수 검색143. 고정 서비스 총량이나 팀원의 최신 데이터 병합 결과가 아닌 이번 DB·검색 조건의 실제 관측이다.

검증 로그와 JSON은 작업공간 `outputs/milispot-catalog-ui/instrumentation.txt`, `runtime-smoke.json`. 기본 테스트 실행기 실패와 대체 로직 실행 성공은 구분해서 읽어야 한다. `git diff --check` PASS. 원본 정적 PNG12개/합계5,061바이트, 슬롯별 가로·세로 지정, 앱에 임시 Figma asset URL 없음.

## 가상 기기 실행 시 관측

- 전체 검사 후 cold 실행은 `Status: ok`, `LaunchState: COLD`,9,658ms. 실제 Naver 타일·시청 위치·혜택 마커·숫자 없는 검색/카테고리·우측 위치/목록·카드 미선택 상태를 기기 전체 캡처에서 확인했다.
- 다만 기존 AVD에서 `Process system isn't responding` / `System UI isn't responding` 경고가 반복됐다. `ranchu` / `RestStop_API34` /qemu1인 테스트 가상 기기임을 확인하고 데이터 삭제 없이 guest OS만 재시작했다. 앱 설치와 DB는 유지됨을 확인했다. 재시작 후 한 번의 cold 시작은12.7초 timeout을 반환했지만 이후 실제 지도 타일은 표시됐다. 정상 시작 성능/장기 안정성 검증으로 확대하지 않는다.
- 재시작 뒤 `RuntimeSmokeTest`만 다시 실행: `OK (1 test)`,55.624초, 기존 안전 처리로 정확한 System UI 경고를 닫은 기록(`systemUiDialogDismissed=true`) 및 전체 탐색 흐름 PASS. 별도 `runtime-recovery.txt/json`에 저장해 최종19개 검사 로그를 덮어쓰지 않았다. 시스템 오류창을 숨기는 설정·앱 데이터 초기화는 하지 않았다.
- `map-final.png`는 실제 기기 전체 지도 캡처. `catalog-runtime-qa.png`는 실제 Compose 앱 화면 캡처로, OS 상태바/경고창을 포함하는 기기 전체 이미지와 구분해야 한다. UI의 샘플 렌더가 아니다.
- 복구 검사 후 일반 앱 재실행: `Status: ok`, `LaunchState: COLD`,7,017ms. `final-observed.png`에서 실제 Naver 타일/마커와 우측 버튼을 다시 확인했다. 실제 native 계층에서 혜택찾기 탭 위치를 확인해 이동한 뒤 `catalog-final.png`를 캡처했다. 카테고리 카운트 로딩이 끝난 전체7/병원4 등의 표시, 실제 업소 카드, 검색/필터와 선택된 혜택찾기 탭을 확인하고 해당 화면을 열어 두었다. 이 두 파일이 최종 기기 전체 화면 확인 자료다. `catalog-runtime-qa.png`와 초기 `catalog-final.png` 중간 캡처는 최종 관측과 혼동하지 않아야 한다(`catalog-final.png`는 최종 정상 화면으로 갱신됨).
- OS 경고의 근본 원인을 해결하거나 장기 안정성을 보장한 것은 아니다. 최종 관측 시에는 경고창 없이 지도와 혜택찾기 표시/이동이 정상이며 실기기 검증은 별도로 필요하다.
- 후속 시각 정리 후보: SDK 기본 축척 바가 우측 목록 버튼 아래와 일부 겹칠 수 있어 별도 여백/위치 검토 가능. 지도/검색 범위 정책 변경은 아님.

## 검증 범위 제한

위치는 사용자 실제 위치가 아닌 공개된 서울 시청 모의 GPS다. 실제 태블릿 GPS, 서버 계정 생성·로그인 제출, 다른 기기 찜 동기화, 후기/사진 게시, 전화·네이버 외부 앱 실행 및 장기 성능은 이번 UI 검증 밖이다. 기존 인증 준비 안내/로컬 계정·관리자 경로는 유지했다. 기타 화면의 전체 Figma 일치 여부를 이번 결과로 주장하지 않는다.
