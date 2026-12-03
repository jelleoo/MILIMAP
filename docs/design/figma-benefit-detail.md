# 혜택 상세 UI · Wanted Sans

Issue #252 후속. Figma `OPfJRV7bcTRWojpD3brASZ`의 `56:5220` 상세/후기 화면을 Native Compose로 구현한다. 원본은 시각적 기준이며 예시 업소·사진·할인·영업시간·후기·교통 안내를 제품 데이터로 복사하지 않는다.

## 화면 대응

- 56dp 헤더와 사용자 요청의 큰28dp 꺾쇠(뒤로 글자는 접근성 설명으로만 유지),256dp 동적 사진 hero, 실제 출처 배지·평점·혜택 상태.
- 실제 업종/상호/전체 주소/현재 위치에서 계산되는 직선거리. 공유는 실제 업소명·주소·혜택만 Android 선택창으로 전달한다. 자동 발송하지 않는다.
- 민트→흰색→연회색 12dp 혜택 카드/검은4dp 받침,20sp 실제 혜택, 실제 이용 조건. ‘상시/단독’이나 추가 무료 서비스를 추측하지 않는다.
- 대상/증빙/전화/출처/최근 확인을 원래 DB 필드에서 읽는다. 누락은 방문 전 문의로 구분한다. 이용 가능 상태도 현장 보장으로 표시하지 않는다. 원문 출처 링크는 이전 사용자 요청대로 다시 추가하지 않는다.
- 위치 카드: 유효 좌표 쌍과 Maps 키가 있을 때만 기존 Naver SDK `BenefitMap`을 재사용해 업소1개를 표시한다. 내 위치나 지도 탐색 검색 범위를 변경하지 않으며 가짜 지도 캡처를 사용하지 않는다. 좌표가 없으면 명시적 안내와 기존 주소 검색 fallback을 유지한다. Naver 로고를 가리지 않는다.
- 실제 후기 최대2개/실제 사진/방문일·이용한 혜택. 부대/계급/샘플 방문 경험을 생성하지 않는다. 후기 목록과 작성은 기존 경로에 연결하고 기존 수정/삭제/신고/로그인 정책을 유지한다.
- 하단 찜/전화/외부 지도 고정. 가짜 찜 수는 저장 상태로 대체한다. ‘길찾기’가 아닌 기존 place/search 기능에 맞춰 ‘네이버 지도에서 보기’로 표시한다. 운영팀의 기존 사진 업로드는 상세 하단에 유지한다.

## 정적 자산

원본 PNG19개 `drawable-nodpi/detail_figma_*.png`,합계9,246바이트. 기본 export를 사용했으며 임시 URL은 앱에서 참조하지 않는다. 원본 bitmap 화면 전체/예시 음식 사진/예시 강남 지도 캡처를 앱에 붙이지 않는다. 아래 치수는 가로×세로dp이며 각 callsite에서 명시한다.

| 접미사 | 원본 node | 슬롯 |
| --- | --- | --- |
| source |56:5229|14.667×14|
| star |56:5237|15×14.25|
| status |56:5243|11.667×11.667|
| share |56:5255|16.438×18.083|
| pin |56:5258|12×15|
| distance |56:5263|7.583×12.542|
| benefit |56:5269|8.333×16.667|
| bonus |56:5283|16.667×17.833|
| eligibility |56:5294|12×15|
| check |56:5317|15×17|
| requirement |56:5325|15×17|
| warning |56:5331|15×17|
| map |56:5342|13.5×13.5|
| map_pin |56:5352|10×13.333|
| reviews |56:5361|9.167×18.333|
| review_star |55:637|13.333×12.667|
| heart |56:5426|18.125×16.979|
| phone |56:5432|16.396×16.417|
| route |56:5435|16.667×16.667|

기존28dp 뒤로 자산은 사용자 요청을 우선하여 재사용한다. 찜하지 않은 상태는 기존 앱의 회색 윤곽 하트, 저장된 상태는 원본의 빨간 채움 PNG로 구분하며 접근성 selected 상태도 실제 저장 상태를 따른다. hero 사진은 실제 URL/placeholder를 공급하며 기존 `StoreImage`에 shape 기본값을 유지한 선택 인자만 추가해 hero의 사각 geometry를 지원한다. 다른 화면의 기본 사진 모양은 바꾸지 않는다.

## 사용자 선택 글꼴

2026-12-03 사용자가 **Wanted Sans** 선택. 기존 Noto/시스템 기본을 바꾸라는 사용자 요청이 원본 Figma 글꼴보다 우선한다.

- 공식 출처: https://github.com/wanteddev/wanted-sans
- 고정 commit: `02c9b822349c188ada95f9e2d90c2ed18f853235`
- `packages/wanted-sans/fonts/ttf/`의 Regular400/Medium500/SemiBold600/Bold700/ExtraBold800 원본을 `res/font`에 포함. 파일을 수정하거나 subset하지 않았다.
- `assets/licenses/wanted-sans-OFL.txt`에 저작권/OFL1.1 전문 포함. 다운로드된 파일들의 Git blob hash가 공식 tree와 일치함을 확인했다.
- Material Typography15역할 및 커스텀 BasicTextField5곳에 적용. 외부 네이버 지명/SDK 기본 마커 bitmap/키보드/Android 시스템 글꼴은 바꾸지 않는다. 네트워크 글꼴 공급자나 신규 라이브러리는 추가하지 않는다. 원래 글자 크기·행간·동작을 유지하고 글꼴만 교체한다.

| 파일 | 공식 blob SHA |
| --- | --- |
| wanted_sans_regular.ttf |c68b8f57fbd2a8cfade73d73625a7d87a07e1964|
| wanted_sans_medium.ttf |6a3f7451a85c6c10c425f072b42986fd74ad1311|
| wanted_sans_semibold.ttf |1c2aa98e84362e5c7a20a24aca38e0d692c35c5c|
| wanted_sans_bold.ttf |fc03957798ce84576a3f7dad106d31e7a4b9dcb3|
| wanted_sans_extrabold.ttf |4d3c053272d9d6862ef6b99caeabad98e3836242|
| license |de64d7050da4906548292a504c8da5ac04957a79|

DB/서버/API 계약/Room/seed/동기화/카테고리 공통화와 다른 화면의 재디자인은 이번 범위가 아니다. 최신 dev 데이터·ops 변경은 확인만 하고 현재 미커밋 UI 작업을 덮어쓰거나 임의 병합하지 않았다.
