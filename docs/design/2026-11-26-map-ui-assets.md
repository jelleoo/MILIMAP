# 지도 화면 Figma 연결·정적 자산

원본: [MILISPOT 지도 탐색 56:4335](https://www.figma.com/design/OPfJRV7bcTRWojpD3brASZ/?node-id=56-4335), 390×916.

## 화면 대응

- `FigmaMapScreen`: 흰색 56dp 위치 헤더, 검색 pill, 가로 카테고리/출처 필터, 지도 조작 버튼, 하단 미리보기와 목록 sheet.
- `FigmaMapBenefitCard`: 원본의 16dp 여백·라운드, 업종/거리/찜, 업소/출처/주소/사진, 실제 혜택·조건, 전화·네이버 지도·상세.
- `NaverMapPanel` + `FigmaMarkerIcon`: 실제 Naver SDK 지도와 좌표 유지. 텍스트 capsule/pointer는 네이티브 도형으로 그리며 원본 SVG 경로를 임의 추출하지 않음. 이름/혜택이 다른 마커 캐시는160개로 제한. 실제 지도 마커 수 제한300은 기존대로 유지.
- `ExpandedMiliSpotRoot`: 지도 탭에서만 원본의 흰색 64dp 5탭 바. 다른 화면은 이번 작업의 픽셀 일치 범위가 아님.

## 데이터에 따른 의도적 차이

- 원본의 정적 지도·샘플 CGV/스타벅스 등은 사용하지 않음. 실제 지도와 DB 업소만 표시.
- `반경 1km`는 실제 고정 검색 반경이 아니므로 `지도 범위`/`주변 탐색`으로 대체.
- HOT는 인기 데이터가 없으므로 선택된 마커에만 `선택`으로 표시.
- 할인율은 단일 명시적 정수 백분율만 숫자 표시. 범위·최대/최소·다중 할인율·모르는 정보는 `혜택`으로 표시. 상세 본문에는 실제 원문 유지.
- 업소 사진은 기존 공유 사진 URL 사용. 없으면 `사진 준비 중`. Figma 샘플 사진을 다른 업소 사진으로 재사용하지 않음.
- 찜·알림 dot는 실제 상태에 연동. 출처 배지는 소속/인증을 보증하지 않음.
- 원본 복수 혜택 배지는 확인된 추가 혜택 필드가 없으면 늘리지 않음.
- ‘길찾기’라고 표시하지 않고 기존 실제 기능에 맞춰 `네이버 지도에서 보기`로 표시. 기존 외부 지도 URL 동작 유지.
- 지역 선택, 구별 필터, 정보 새로고침은 위치 헤더에서 열고, 좌표 없는 업소도 목록에서 접근 가능.
- 실기기 높이·시스템 여백에 대응하는 레이아웃으로 원본 전체 캔버스를 이미지처럼 축소하지 않음.

## 정적 아이콘

`app/src/main/res/drawable-nodpi/map_figma_*.png`에 Figma 노드 export를 그대로 저장. 노드 기본 PNG export를 사용했으며 앱 실행 중 임시 Figma URL에 의존하지 않음. 각 callsite는 원본 가로/세로 비율의 명시적 dp를 사용. 헤더는 동일 원본 컴포넌트53의 아이콘을 사용. 원본 nav vector5종은 이전 작업에서 확보한 `ic_milispot_*`를 재사용.

| 파일 | 원본 노드 | PNG 바이트 |
| --- | --- | --- |
| map_figma_search.png | 56:4458 | 473 |
| map_figma_target.png | 56:4469 | 606 |
| map_figma_plus.png | 56:4440 | 270 |
| map_figma_minus.png | 56:4444 | 176 |
| map_figma_compass.png | 56:4447 | 545 |
| map_figma_refresh.png | 56:4451 | 508 |
| map_figma_check.png | 56:4479 | 243 |
| map_figma_food.png | 56:4484 | 331 |
| map_figma_culture.png | 56:4489 | 346 |
| map_figma_lodging.png | 56:4494 | 149 |
| map_figma_heart.png | 56:4514 | 361 |
| map_figma_source.png | 56:4522 | 405 |
| map_figma_info.png | 56:4544 | 468 |
| map_figma_phone.png | 56:4550 | 429 |
| map_figma_route.png | 56:4553 | 407 |
| map_figma_chevron.png | 56:4560 | 249 |
| map_figma_location.png | 53:346 | 513 |
| map_figma_down.png | 53:350 | 238 |
| map_figma_bell.png | 53:354 | 448 |
| map_figma_selected.png | 56:4420 | 344 |
| map_figma_distance.png | 56:4510 | 395 |
| map_figma_ticket.png | 56:4534 | 364 |

모든22개 파일의 크기>0 및 PNG 시그니처를 확인. 검색/지도 버튼/필터/헤더는 `FigmaMapScreen.kt`, 카드는 `FigmaMapBenefitCard.kt`, 선택 마커 왕관은 `FigmaMarkerIcon.kt`에서 사용한다. 원본 red heart는 실제 찜 상태에서만, 미저장 상태는 기존 원본 outline vector를 사용한다.
