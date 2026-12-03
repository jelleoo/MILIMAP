# ADR 0002: Figma 확장 UI와 Supabase 공유 기능

- Status: Accepted (사용자 2026-11-26 구현안 승인)
- Issue: #252
- Baseline: dev 0d8d54f + 현재 위치 UX 통합 3ef32e9

## 결정

Android/Compose, Naver SDK, Repository → ViewModel → UiState → Compose 및 Room 로컬 Source of Truth를 유지한다. Supabase Auth/Postgres/Storage를 계정 간 공유 기능에 사용한다. Android 7(API 24) 지원을 유지하기 위해 기존 HTTPS/serialization 기반 어댑터를 사용하고 Supabase Kotlin SDK 도입으로 minSdk를 올리지 않는다.

서버 사용자 계정과 기존 로컬 계정은 다른 신원이다. 로컬 비밀번호·관리자 플래그를 서버로 복사하거나 같은 이메일만으로 연결하지 않는다. 로컬 모드는 명시적으로 구분하고, 찜 이관은 본인 확인·선택 후에만 수행한다. 인증 토큰은 Android Keystore로 암호화하고 Room/로그/저장소에 평문 저장하지 않는다.

Room migration은 새 캐시/기기 설정 테이블만 추가하며 기존 benefits/users/favorites/seed_state를 삭제하지 않는다. 서버 응답은 사용자별 scope의 Room 캐시를 거쳐 UI에 제공한다. 미설정/오프라인/권한 오류를 빈 목록이나 성공으로 위장하지 않는다.

## UI와 범위

지도부터 시작하고 홈/지도/혜택/찜/MY 5개 탭을 유지한다. 원본의 민트·딥그린, 카테고리 타일, 사진 영역, 스티커 카드, 평점/후기를 Compose로 재현한다. 실제 사진이 없으면 명시적 카테고리 placeholder를 사용하며 Figma 샘플 사진·할인·별점·업소를 제품 데이터로 넣지 않는다.

리뷰/사진(최대3장)/신고, 제보/운영팀 검수/처리 알림, 관심 지역/카테고리 및 수동 전역일 D-day를 추가한다. 군 신분 선택은 self-declared 속성이며 인증 배지가 아니다. 신원 인증/밀리패스/신분증/쿠폰/예약/결제/푸시는 미연동 상태로 표시한다.

## 보안과 데이터 경계

RLS와 서버 함수가 수정 권한을 강제한다. 관리자 권한은 서버 전용 테이블에서 관리하고 사용자 metadata/첫 가입자/클라이언트 플래그로 승격하지 않는다. API seed 업소와 운영팀 수동 업소를 구분한다. 사용자 제보 승인도 반영 대기이며 canonical/seed 자동 수정이 아니다. ProductionAction=NONE 게이트와 기존 승인 원장 흐름을 유지한다.

사진은 picker 선택 → 크기 제한 → JPEG 재인코딩(EXIF 미복사) → 본인 경로의 private bucket 저장을 따른다. MIME/크기/소유권/공개 리뷰 연결을 서버에서도 검사한다. 원문 파일·군 신분증·위치 EXIF를 업로드하지 않는다.

## 검증

기존 위치/계정/찜/관리자 회귀, migration, 권한 격리, 네트워크 오류/취소, 중복 제출, 사진 제한을 검증한다. 실서버가 준비되기 전 테스트와 실제 공유 동작 검증을 구분한다. 유료 리소스는 별도 비용 승인 없이는 생성하지 않는다.
