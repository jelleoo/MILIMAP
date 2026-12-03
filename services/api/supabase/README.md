# MILISPOT 공유 MVP 서버

Issue: [#252](https://github.com/jelleoo/MILIMAP/issues/252). 개발용 Supabase 프로젝트이며 공개 서비스 출시 승인을 의미하지 않습니다.

## 현재 연결

- 조직: `jelleoo's Org`
- 프로젝트: `milispot-mvp`, 서울(`ap-northeast-2`)
- 프로젝트 주소: `https://kqebjgkivhsiihpriebq.supabase.co`
- [관리 화면](https://supabase.com/dashboard/project/kqebjgkivhsiihpriebq)
- 생성 시 서비스가 반환한 비용 견적: 월 $0. 유료 플랜 변경/SMTP 구매/과금 설정 변경은 하지 않았습니다.
- 기존 중지된 프로젝트는 변경하지 않았습니다.
- 기존 승인된 Android seed 1,018개를 **ID를 유지한 공유 기능용 업소 레지스트리**에 복제했습니다. 원본 seed/canonical/운영 데이터 파이프라인을 바꾸지 않았습니다.

## 팀원 Android 연결

Android Studio에서 `apps/android`를 열고, 각자의 **커밋하지 않는** `local.properties`에 다음을 추가합니다. Naver/MMA 설정과 `sdk.dir`은 기존대로 유지합니다.

```properties
SUPABASE_URL=https://kqebjgkivhsiihpriebq.supabase.co
SUPABASE_PUBLISHABLE_KEY=프로젝트의_Publishable_key
```

Publishable key는 프로젝트 Settings → API Keys에서 확인합니다. 앱에는 `sb_publishable_...`만 허용합니다. `sb_secret_...`와 legacy service_role은 절대 앱에 넣지 않습니다. 공개 키 자체는 서버 관리자 권한이 아니며 실제 보호 경계는 로그인 토큰과 RLS입니다.

공유 서버 설정이 없더라도 지도·혜택 조회와 기존 기기 계정은 유지됩니다. 기존 기기 계정과 Supabase 계정은 별개입니다. 이메일만 같다는 이유로 계정/찜을 자동 병합하지 않습니다.

## 첫 계정 및 운영팀 권한

1. 앱의 마이밀리에서 회원가입합니다. 선택한 군 신분은 자기기입이며 검증 완료로 표시하지 않습니다.
2. 이메일의 인증 링크를 확인한 뒤 앱에서 이메일/비밀번호로 로그인합니다. 인증 전에는 로그인 완료로 처리하지 않습니다.
3. **공개 사용자 가입 전에는 Auth 메일 발송 설정을 반드시 점검하세요.** Supabase 기본 발송기는 팀 테스트용 제한이 있으므로 임의의 친구 이메일도 발송된다고 가정하면 안 됩니다. 외부 공개에는 별도 SMTP 설정·발신 도메인·발송 제한 확인이 필요합니다. 이 작업에서는 SMTP를 구매하거나 연결하지 않았습니다.
4. Authentication → URL Configuration에서 서비스가 소유하는 실제 HTTPS 이메일 인증 완료 주소를 설정하세요. 현재 앱은 비밀번호 로그인 방식이며 이메일 확인 콜백에서 받은 임의 토큰으로 자동 로그인하지 않습니다. 기본 localhost 이동 주소는 공개 배포 전에 교체해야 합니다.
5. 올바른 가입 사용자 UUID를 Authentication → Users에서 확인한 뒤, 프로젝트 소유자가 SQL Editor에서 다음 명령을 실행합니다. 실제 UUID는 직접 확인해야 하며 앱의 첫 가입자를 자동 운영팀으로 지정하지 않습니다.

```sql
insert into private.admin_members(user_id)
values ('확인한_가입_사용자_UUID'::uuid)
on conflict do nothing;
```

권한 부여 후 로그아웃/로그인하면 운영 관리가 표시됩니다. 기기 로컬 관리자 권한은 서버 운영팀 권한을 부여하지 않습니다. 실제 사용자 계정 생성과 관리자 지정은 아직 진행하지 않았습니다.

공식 안내: [API 키 구분](https://supabase.com/docs/guides/getting-started/api-keys), [이메일 로그인과 발송 설정](https://supabase.com/docs/guides/auth/passwords), [이메일 이동 주소](https://supabase.com/docs/guides/auth/redirect-urls).

## 데이터와 권한

`migrations/`를 이름 순서대로 적용합니다. 현재 개발 프로젝트에는 001~004 적용 완료입니다. 재실행하여 중복 생성하지 말고 새 변경은 후속 migration으로 추가하세요.

- `profiles`: 본인만 조회/설정 변경. 군 신분/관심사/전역일은 공개 후기와 분리.
- `review_authors`: 공개 후기 작성자 또는 본인/운영팀에게만 UUID/닉네임 노출. 이메일·관심사·군 유형 없음.
- `businesses`: 공식/승인 seed 레지스트리는 일반 앱 운영팀도 수정 불가. `managed=true`, `cloud_...` ID의 자체 등록분만 운영팀 CRUD 가능.
- 신규 자체 혜택은 확인 필요로 등록. 이용 가능 변경은 출처 URL과 확인일 필요. 좌표는 검증한 값만 입력. 좌표를 모르면 두 칸 모두 비움.
- `reviews`: 본인 업소별 한 개, 별점1~5, 후기10~2,000자, 미래 방문일 불가. 본인만 수정/삭제, 운영팀만 숨김/복원.
- `review_photos`: 후기별 최대3장, 본인 소유 경로만 등록. 원본 위치 메타데이터를 제거하고 JPEG로 재인코딩 후 private Storage에 업로드.
- `favorites`: 본인만 조회/등록/삭제. 신규 API 업소가 서버 레지스트리에 아직 없으면 공유 기능에 먼저 운영팀 검수가 필요합니다. 클라이언트가 공식 업소를 임의 생성하지 않습니다.
- `benefit_reports`: 제보 본인/운영팀만 조회. 검수 완료는 `APPROVED_FOR_RELEASE`로 기록하되 **공식 데이터·seed·canonical을 자동 변경하지 않음**.
- `review_flags`: 타인의 공개 후기 신고. 운영팀은 신고 사유와 대상 ID를 확인하고 숨김/복원 가능.
- `notifications`: 본인 알림만 조회/읽음 표시. 처리 알림은 서버 함수가 생성. OS 푸시 구현 아님.
- `review_feed`, `review_summaries`, `my_review_feed`: security-invoker 뷰로 RLS 적용. 공개 뷰는 숨김 후기/별점/사진 제외.
- `review-media`, `business-media`: 5MB JPEG, 서명된 단기 URL로 표시. 업소 사진 등록은 서버 운영팀만 가능하며 사용 권한 확인 필요.

토큰은 Android Keystore AES-GCM으로 암호화하여 앱 전용 저장소에 보관합니다. Room에는 토큰 대신 `public`, `user:<UUID>`, `preferences:<UUID>` 별 캐시를 저장합니다. 서버의 자체 혜택만 `CLOUD_MANAGED`로 별도 Room upsert하여 지도에 통합합니다. 서버 삭제분은 로컬에서 종료 처리하여 기존 계정·찜을 삭제하지 않습니다.

방문일은 앱과 Data API 요청 모두 한국 시간(`Prefer: timezone=Asia/Seoul`)으로 검증합니다. 전역일·관심 지역·카테고리 설정은 현재 owner-scoped **기기 설정**이며 아직 기기 간 동기화하지 않습니다.

## 검증과 남은 범위

`tests/rls_rollback.sql`은 두 테스트 사용자와 업소를 트랜잭션 안에서 만들고 마지막에 모두 rollback합니다. 실제 이메일을 보내거나 테스트 자료를 제품에 남기지 않습니다. 본인 권한·타인 접근 차단·운영팀 분리·공식 업소 보호·사진 제한·숨김 후기 비공개를 확인합니다.

Android의 Room v4→v5는 `social_cache`만 추가합니다. 계정/찜/혜택/시드 기록은 그대로 유지하며 `BenefitMigrationTest`가 이를 검사합니다.

정식 배포 전 필수: 실제 이메일 가입/인증/다른 기기 로그인과 사진 업로드 종단 테스트, 명시적 운영팀 지정, SMTP, 이용약관·개인정보 처리방침·게시물 신고 운영·계정 삭제/보존 절차·권리 침해 사진 대응, 릴리스 지도 키/서명 설정. 군인 인증·쿠폰·결제·예약·OS 푸시는 구현하지 않았습니다.

보안 점검에서 security-definer **뷰** 2개 지적은 invoker 뷰 + 공개 닉네임 전용 테이블로 수정했습니다. 남아 있는 [익명 권한 함수 경고](https://supabase.com/docs/guides/database/database-linter?lint=0028_anon_security_definer_function_executable)는 RLS에서 쓰는 `is_app_admin()`의 boolean 확인이며, [로그인 사용자 권한 함수 경고](https://supabase.com/docs/guides/database/database-linter?lint=0029_authenticated_security_definer_function_executable)는 서버에서 다시 운영팀 membership을 검사하는 검수 RPC입니다. 비로그인/일반 사용자의 검수 시도 차단은 rollback 테스트로 검증했습니다. 경고가 없다는 의미나 정식 보안 감사를 대체한다는 의미는 아닙니다. 공개 배포 전 업로드 남용 제한·고아 파일 정리 정책도 추가 검토해야 합니다.

현재 프로젝트는 연결 도구를 통해 SQL을 적용했으므로 Supabase CLI를 도입할 때는 원격 migration history와 로컬 파일 버전을 먼저 맞추세요. 기존 프로젝트에 바로 `db push`를 실행하여 같은 테이블을 재생성하지 마세요.

레지스트리는 현재 seed ID를 기준으로 합니다. 향후 API 업소 추가/ID 정정에는 서버 검수 import와 ID alias 이전 정책이 필요합니다. 자동으로 다른 지점의 리뷰·찜을 합치지 마세요.
