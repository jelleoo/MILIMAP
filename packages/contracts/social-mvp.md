# 공유 기능 계약 · 개발 MVP

Issue #252, ADR 0002. 공용 canonical/seed 데이터 계약을 대체하지 않습니다.

| 기능 | 경로 | 주체/조건 |
| --- | --- | --- |
| 이메일 가입/로그인/갱신 | `/auth/v1/signup`, `/auth/v1/token` | 공개 앱 키 + 본인 이메일/비밀번호; 가입 확인 전 세션 없음 |
| 본인 프로필 | `/rest/v1/profiles?id=eq.<UUID>` | 본인 JWT, 자기기입 군 유형은 실제 인증 아님 |
| 운영팀 판별 | `/rest/v1/rpc/is_app_admin` | private 명시적 membership만 권한 부여 |
| 공개 후기/집계 | `/rest/v1/review_feed`, `/rest/v1/review_summaries` | 공개 후기만. 별점 없으면 임의 평균 금지 |
| 내 후기 | `/rest/v1/my_review_feed` | 본인 JWT, 숨김 내역 포함 |
| 후기 작성/수정/삭제 | `/rest/v1/reviews` | 본인 UUID, 업소당1개, 별점1~5, 10~2000자 |
| 후기 사진 | `/rest/v1/review_photos` | JPEG≤5MB, 최대3, `<본인UUID>/<후기UUID>/<사진UUID>.jpg` |
| 찜 | `/rest/v1/favorites` | 본인 UUID + 서버 등록 업소ID |
| 혜택 제보 | `/rest/v1/benefit_reports` | `NEW/ERROR/ENDED`, 제출은 `SUBMITTED` |
| 제보 검수 | `/rest/v1/rpc/moderate_report` | 운영팀, `IN_REVIEW/NEEDS_INFO/APPROVED_FOR_RELEASE/REJECTED` |
| 후기 숨김/복원 | `/rest/v1/rpc/moderate_review` | 운영팀, 일반 사용자는 status 변경 금지 |
| 내 알림 | `/rest/v1/notifications` | 본인 조회 + read_at만 수정 |
| 자체 혜택 CRUD | `/rest/v1/businesses?managed=eq.true` | 운영팀, cloud_UUID ID, 기존 공식 행 불변 |

혜택 ID는 Android seed와 동일하게 보존합니다. DB의 사용자 UUID와 기존 기기 계정 Long ID는 섞지 않습니다. 클라이언트의 `isAdmin`, user_metadata, 군 유형은 서버의 권한 근거가 될 수 없습니다.

공유 API 응답은 Room 캐시를 거쳐 ViewModel에 전달합니다. 캐시의 owner scope를 조회 조건으로 반드시 사용합니다. `CLOUD_MANAGED`는 공유 자체 혜택용 로컬 sourceType이며 공공 canonical에 넣을 sourceType이 아닙니다.

데이터 페이지당500개를 최대40페이지까지 수집합니다. 한도 초과/오류 시 부분 목록으로 캐시를 덮어쓰지 않습니다. 업소 상세 공개 후기는 최신100개를 조회하며 이를 전체 개수로 표시하지 않고 별도 집계값을 사용합니다.

제보 검수는 ProductionAction=NONE을 유지합니다. 검수 완료 후에도 기존 팀의 검증·출처·발행 승인 과정을 통과해야 seed/canonical에 반영합니다.
