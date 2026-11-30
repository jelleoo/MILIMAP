# MILIMAP Ops Console (`apps/ops-web`)

개발자·운영자 전용 **내부 데이터 자동화 모니터링 및 수동 확인 웹 콘솔**입니다.
앱 사용자(장병)용 서비스가 아니며, `ProductionAction=NONE` 원칙을 유지한 채 자동 파이프라인이 애매하게 판정한 항목을 사람이 직접 확인하고 `BenefitReleaseApprovalLedger` (v1) JSON을 생성해 검증기(`tools/data/validate-benefit-release-approvals.ps1`)에 전달하는 용도입니다.

---

## 1. 주요 기능

1. **자동화 현황 대시보드 (`자동화 현황`)**
   - 번들 시드 기준선 (`seedVersion`, 총 건수, 지도 핀 커버리지)
   - 주간 공식 출처 드리프트 점검 결과 (`weekly-drift-summary.json` — 병무청, 동두천시, 파주시, 양주시)
   - Phase 5 검증 버킷 분포 (`DOMAIN_REVIEW`, `DIAGNOSTIC_HOLD`, `FAST_REVIEW`) 및 각 버킷별 수동 확인 화면 바로가기 버튼
2. **애매한 데이터 · 직접 확인 대기열 (`직접 확인 대기열`)**
   - “직접 확인이 필요합니다” 안내 문구와 사유 코드(`ReasonCodes`, `DiagnosticReasons`) 표시
   - **공식 출처 직접 확인 ↗** (http/https 안전 URL만 허용) 및 **네이버 지도에서 직접 확인 ↗** 링크 제공
   - 정본 CSV vs 최신 관측 결과 비교
   - `tools/data/lib/release/approval-release-contracts.ps1` 계약과 동일한 규칙으로 `BenefitReleaseApprovalLedger` (v1) 레코드 작성·내보내기

---

## 2. 로컬 실행 및 스냅샷 생성

### 스냅샷 JSON 생성 (선택 입력)
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/data/build-ops-dashboard-snapshot.ps1 `
  -WeeklyDriftSummaryJson "C:/path/to/weekly-drift-summary.json" `
  -ReviewQueueSummaryJson "C:/path/to/review-queue-summary.json" `
  -OutputJson "apps/ops-web/public/ops-snapshot.json"
```
(주간 드리프트/리뷰 큐 파일 없이 실행하면 `apps/android/app/src/main/assets/benefits.seed.manifest.json` 기준선만 담긴 스냅샷을 생성합니다. 대시보드 화면에서 JSON 파일을 직접 드래그 앤 드롭으로 불러올 수도 있습니다.)

### 개발 서버 실행 & 검증
```powershell
Set-Location apps/ops-web
npm.cmd install
npm.cmd run dev
npm.cmd run typecheck
npm.cmd run test
npm.cmd run build
```

### 내보낸 승인 원장 검증
대시보드에서 내려받은 `benefit-release-approval-ledger.json`을 검증기로 확인합니다:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/data/validate-benefit-release-approvals.ps1 `
  -HistoryRoot "C:/path/to/history-store" `
  -CanonicalCsvPath "data/canonical/capital-area-military-benefits.csv" `
  -CoordinateReviewCsvPath "data/canonical/reports/poi-coordinate-review-candidates-20261130-v16.csv" `
  -ApprovalLedgerJsonPath "C:/path/to/benefit-release-approval-ledger.json"
```

---

## 3. 무료 배포 및 개발자 전용 잠금 (Cloudflare Pages + Access + GitHub Actions)

### A. 수동 초기 배포 + GitHub Actions 자동 재배포 (`dev` 연동)
1. Cloudflare Pages에서 Direct Upload 프로젝트(`milimap-ops-web`)를 생성합니다.
2. GitHub 저장소(`Settings → Secrets and variables → Actions`)에 아래 2개 Secret을 등록합니다:
   - `CLOUDFLARE_API_TOKEN`: Cloudflare Profile → API Tokens → `Create Token` → `Account · Cloudflare Pages · Edit` 권한 토큰
   - `CLOUDFLARE_ACCOUNT_ID`: Cloudflare 대시보드 Account ID
3. 이후 아래 두 워크플로가 자동으로 `milimap-ops-web.pages.dev`를 최신 상태로 유지합니다:
   - `.github/workflows/deploy-ops-web.yml`: `dev` 브랜치에 `apps/ops-web/**` 또는 시드 매니페스트 변경이 머지되면 자동 검증·빌드 후 Cloudflare Pages 배포 (`workflow_dispatch`로 수동 배포 및 실시간 드리프트 포함 배포도 가능)
   - `.github/workflows/weekly-benefit-drift-check.yml`: 매주 주간 출처 점검 결과를 `ops-snapshot.json`에 반영해 자동 재배포

### B. Cloudflare Zero Trust Access로 개발자 전용 잠금 (50명까지 영구 무료)
- Cloudflare Zero Trust → **Access controls** → **Applications** → **Add an application (Self-hosted)**
- **Public hostname:** Custom input으로 `milimap-ops-web.pages.dev` 입력
- **Policy:** `Allow` + `Emails`에 팀 개발자 이메일만 추가 (기본 One-time PIN 인증으로 외부 접근 차단)

---

## 4. 관리자 페이지 내 "지금 갱신" 버튼 연동 (B안: 대시보드 + 앱 시드 동기화)

상단 헤더 및 `최근 갱신 현황` 카드의 **지금 갱신** 버튼은 Cloudflare Pages Function(`/api/refresh`)을 통해 아래 두 GitHub Actions 워크플로를 `dev` 기준으로 즉시 실행합니다:

1. `.github/workflows/weekly-benefit-drift-check.yml` (`fail_on_fetch_error=false`): 공식 출처 4곳을 즉시 점검해 `ops-snapshot.json`을 최신화하고 관리자 페이지를 재배포합니다. (`ProductionAction=NONE` 유지 — 미승인 신규 항목은 앱에 자동 반영되지 않음)
2. `.github/workflows/deploy-public-benefit-seed.yml` (`bootstrap=false`): `dev`에 승인·반영된 최신 앱 시드(`milimap-data.pages.dev`) 공개 배포 및 해시 정합성을 검증·반영합니다. (버전별 분리 경로 `/v/<seedVersion>/` 사용으로 실행 중인 앱과 충돌하지 않음)

### 원클릭 실행 1회 설정 (`GITHUB_DISPATCH_TOKEN`)
1. GitHub → `Settings` → `Developer settings` → `Personal access tokens` → **Fine-grained tokens** 생성
   - **Repository access:** `Only select repositories` → `jelleoo/MILIMAP`
   - **Permissions → Repository permissions:** `Actions` = **Read and write** (그 외 권한 불필요)
2. Cloudflare Dashboard → **Workers & Pages** → `milimap-ops-web` → **Settings** → **Variables and Secrets** → **Production**에 Secret 추가
   - Name: `GITHUB_DISPATCH_TOKEN`
   - Value: 위에서 발급한 Fine-grained PAT
3. 저장 후 별도 재배포 없이 관리자 페이지의 **지금 갱신** 버튼이 즉시 활성화됩니다. (미등록 상태에서도 GitHub Actions 수동 실행 링크와 스냅샷 다시 불러오기 폴백이 동작합니다.)
