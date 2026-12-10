# 현재 작업 안내

이 문서는 팀원과 Codex가 저장소를 clone한 뒤 가장 먼저 확인하는 현재 개발 진입점입니다.

## 최신 `dev` 상태 (2026-12-10)

- **공식 출처 정본·번들 시드·대시보드 확장 (`seedVersion 17`, 2026-12-10):**
  - 4개 공식 출처(양주시 최신 공고 `nttNo=210303` XLSX `19,383B` · 병무청 나라사랑가게 수도권 · 동두천시 · 파주시) 주간 드리프트 반영 및 기존 직접 확인 대기열(`147`건) 전수 다중 교차검증(SDSC2 · 행정안전부 위치정보요약DB 2026-10 · JUSO · 네이버 API Hub · 카카오 상호·전화 교차검증 전용)을 수행해 기준선 통과분만 정본(`1,375` → `1,416`건, 신규 `+41`건)과 Android 번들 시드(`seedVersion 16 → 17`, `1,264` → `1,330`건, `+66`건; `PUBLIC_EVIDENCE` 996 + `LOCAL_GOV` 334; 정확 핀 `1,314`건 `98.8%`)에 승격 반영했습니다(카카오 좌표 저장 0건; `최재실 원헤어` 출처 간 중복 제외 및 미검증·이전·폐업 의심·수원 스캔 PDF·비공식 출처 보류 유지).
  - 기존 양주 음식점 정본(`25`건)에 최신 공식 XLSX의 구체 할인율·`nttNo=210303` URL을 보강하고, 주간 점검용 양주 기준선(`data/canonical/yangju-weekly-baseline.json`)을 Phase 2 테스트 픽스처(`yangju-live-control.json`)와 분리했습니다.
- **공식 출처 정본·번들 시드 확장 (`seedVersion 16`, 2026-11-30):**
  - 4개 공식 출처(병무청 나라사랑가게 수도권 · 양주시 최신 XLSX · 동두천시 · 파주시) 신규분 중 공공 DB(소상공인 상가정보 SDSC2 51건 · 행정안전부 위치정보요약DB 22건) 및 네이버 API Hub(4건)·다중 API 교차검증을 통과한 **77건**을 정본(`1,298` → `1,375`건)과 Android 번들 시드(`seedVersion 15 → 16`, `1,187` → `1,264`건; `PUBLIC_EVIDENCE` 961 + `LOCAL_GOV` 303; 정확 핀 `1,247`건 `98.7%`)에 승격 반영(카카오 좌표 저장 0건; 출처 간 중복 4건 및 미검증 84건 보류).
- **공개 원격 시드 호스팅 라이브 완료 및 주간 드리프트 파이프라인 보강 (`seedVersion 15`, PR #257~#259):**
  - 공개 원격 시드(`https://milimap-data.pages.dev`, Cloudflare Pages Direct Upload, `production_branch=dev`) 배포 및 검증 완료: `/benefits.seed.manifest.json` (`no-cache`), `/v/15/benefits.seed.json`, `/v/15/manual_benefits_seed.json` (`immutable`, 로컬 자산과 `SHA-256-LF-UTF8` 일치).
  - `.github/workflows/deploy-public-benefit-seed.yml` 자동 배포 구성(`MILIMAP_PUBLIC_SEED_ENABLED=false` kill switch 유지; 소유자 전용 `public-benefit-seed` Environment 구성 전까지 저장소 시크릿 폴백). 상세 계약: [`docs/design/remote-seed-ota.md`](design/remote-seed-ota.md)
  - `.github/workflows/weekly-benefit-drift-check.yml`(매주 월요일 04:00 KST, `dev` 기준)은 일부 출처 일시 오류 시에도 Ops 대시보드(`https://milimap-ops-web.pages.dev`, Cloudflare Zero Trust Access 잠금 유지)를 갱신한 뒤 마지막 단계에서 schedule 실패 알림을 유지하도록 보강됨.
- **활성 후속 작업 상태 (2026-11-29):**
  - **Android Remote Seed OTA (`feat/android-remote-seed-ota`, `938bbff`):** 로컬 기본(`false`)/OTA 활성(`-PmilimapRemoteSeedEnabled=true`) Gradle 빌드·린트·유닛 테스트(177건 중 176 통과, 1 스킵, 실패 0) 및 에뮬레이터(`Medium_Phone_API_37.0`) `BundledSeedSynchronizerTest`(7/7)·라이브 `https://milimap-data.pages.dev` v15 E2E·실제 앱 콜드 스타트(`remote_benefit_seed.xml` `completed=true`) 검증 완료. Issue `#252`(Figma Android 공유 MVP 확장)와 공용 파일(`MainActivity.kt`, `MiliSpotViewModel.kt`, `data/**`, `network/**`, `ui/**`, `app/build.gradle.kts`)이 겹쳐 `#252` 원격 브랜치/Draft PR 조율 후 병합 대기(Option B).
  - **보안 격리 강화 (`public-benefit-seed` Environment 재연결):** 저장소 소유자(`@jelleoo`)의 GitHub Environment(`dev` 브랜치 제한) 및 전용 시크릿 등록 후 `.github/workflows/deploy-public-benefit-seed.yml`에 `environment: public-benefit-seed` 재연결 예정.
- **Android 지도 탐색·성능·안정성·보안 개선 완료 (PR #202~#243):**
  - 풀스크린 지도 중심 탐색, 현 지도 영역 재검색, 바텀시트 UX 및 마커 재사용/IO 분리/검색 인덱스 최적화 (`#202`, `#204`, `#208`, `#210`)
  - 찜 보존 diff 기반 Room 동기화 및 병무청 API 업체의 내장 시드 승격 시 단일 트랜잭션 찜 이관 (`#206`, `#229`)
  - 앱 시작 시 6시간 API 자동 동기화 쿨다운 적용 (`#216`, `#217`)
  - Android 보안 하드닝 및 세션 복원 코루틴 누수 수정 (`#234`, `#235`): PBKDF2-HMAC-SHA256 비밀번호 해싱(기존 SHA-256 하위 호환), 비밀번호 마스킹, `allowBackup="false"` 및 DB/SharedPreferences 백업 제외, `cleartextTrafficPermitted="false"`, `sourceUrl`/`tel:` URI 검증, `sessionJob` 취소, `BenefitApiClient` HTTPS/리다이렉트 차단/응답 크기 제한
  - Android 안정화 (`#236`, `#237`): 단일 루트 셸 내비게이션 통합, 관리자 `observeAll()`(`ENDED` 포함) 및 수동 편집 메타데이터 보존·좌표쌍 검증, 경기·인천 MMA API 수도권 시군구 분류, `_uiState.update` 원자적 갱신 및 `Dispatchers.Default` 분리, GPS/네트워크 위치 최신성·정확도 선택 및 한글 안내
  - Android 성능 최적화 (`#240`, `#241`): `BundledSeedSynchronizer` manifest 선확인 fast-path·스트리밍 `sha256LfUtf8`·`ThreadLocal<SimpleDateFormat>`, Compose `mapBenefits`/`LocationVerificationSummary` `remember` 메모이제이션, `MiliSpotViewModel` `computeDispatcher` 오프로드 및 관리자 지연 구독, `BenefitReconciler` 정규식·날짜 포맷 최적화
  - Android 잔여 엣지 버그 및 인증 마무리 (`#242`, `#243`): 로그인/관리자 중복 제출 방지, 관리자 저장 성공 시 폼 초기화 및 `ENDED` 복구 버튼, `tel:` `Uri.fromParts` `#` 인코딩, `toggleFavorite`/`refresh`/`favoriteJob` 동시성 방어, 레거시 SHA-256 로그인 시 PBKDF2 자동 승격 및 가입 입력 검증
- **수도권 정본·번들 시드 확장 및 자동화 운영 도구 보강 (`seedVersion 14`, PR #214~#244):**
  - 행정안전부 위치정보요약DB(출입구 DB) 기반 수도권 좌표 182건 보강(`#214`, `#215`) 및 원클릭 릴리스 컷 도구(`tools/data/invoke-benefit-seed-release-cut.ps1`)의 버전 증가 강제·사전 검증·실패 복구·`-DistrictReferenceJson` 정합성 반영 (`#224`, `#228`, `#244`)
  - 주간 공식 출처 변경 점검 워크플로(`.github/workflows/weekly-benefit-drift-check.yml`, `tools/data/run-weekly-benefit-drift-check.ps1`) 도입 및 응답 구조 검증·양주 최신 XLSX 공고 탐색 반영 (`#218`, `#219`, `#233`)
  - 네이버 POI 검증 캐시 `COMPLETE` 응답 전용 저장 (`#232`), 파이프라인 SSRF/ZIP/공용 CSV 수식 중화/Markdown 이스케이프/스트리밍 HTTPS 크기 제한 하드닝 및 CI GitHub Actions 커밋 SHA 고정 (`#238`, `#239`, `#244`)
- **Approval-to-Public-Release MVP & C-Lite 기본 활성화 완료 (2026-11-20, PR #152~#162):**
  - PR 0 ([#153](https://github.com/jelleoo/MILIMAP/issues/153) / [#154](https://github.com/jelleoo/MILIMAP/pull/154)): Android `BenefitXmlParser` `DefaultHandler2` (`startDTD`/`resolveEntity`) 호환 수정
  - Design v0.2 ([#151](https://github.com/jelleoo/MILIMAP/issues/151) / [#152](https://github.com/jelleoo/MILIMAP/pull/152)): 승인-배포 데이터 흐름 사양 확정
  - PR 1 ([#155](https://github.com/jelleoo/MILIMAP/issues/155) / [#156](https://github.com/jelleoo/MILIMAP/pull/156)): 읽기 전용 Review Queue Summary Exporter (`tools/data/export-phase5-review-queue.ps1`)
  - PR 2 ([#157](https://github.com/jelleoo/MILIMAP/issues/157) / [#158](https://github.com/jelleoo/MILIMAP/pull/158)): `BenefitReleaseApprovalLedger` 검증기 & `benefits.seed.manifest.json` 빌더
  - PR 3 ([#159](https://github.com/jelleoo/MILIMAP/issues/159) / [#160](https://github.com/jelleoo/MILIMAP/pull/160)): Android 매니페스트 기반 `BundledSeedSynchronizer` (`SHA-256-LF-UTF8` 검증, Room `v4` 유지)
  - PR A ([#161](https://github.com/jelleoo/MILIMAP/issues/161) / [#162](https://github.com/jelleoo/MILIMAP/pull/162)): HTML 소스 `C_LITE_V1` 기본 활성화 (`RAW_SOURCE_PAYLOAD = 0`, 비-HTML `MMA/XLSX/HWPX/PDF`는 `LEGACY` 유지)
- **Phase 4 디지털 어댑터 완료 / 스캔 OCR 보류(Deferred):**
  - `P4-0` foundation, `P4-1` HWPX native adapter, `P4-2B` PDF native ruled-grid adapter (`PdfPig 0.1.16`) 구현 완료.
  - 스캔 PDF 한국어 OCR (`Issue #125` / `P4-3` / `P4-3B`)은 Option A 합의에 따라 **공식 보류(Deferred)** 처리(단일 수원 PDF `18`건은 수동 전사 + `PR #158` 승인 원장 경로 적용). `OCR dependency=NOT_APPROVED`, `P4-3B=BLOCKED`.
  - 상세 근거: [Phase 4 OCR deferral & digital closeout](handover/2026-11-20-phase4-ocr-deferral-and-digital-closeout.md)
- **운영 게이트 및 미착수 범위 유지:**
  - `ProductionAction=NONE` (주간 드리프트 워크플로 포함 모든 자동화 도구는 정본·시드를 자동 수정하지 않고 검토 리포트만 생성), Phase 5.2 정식 실행의 `LiveHTTP=NOT_AUTHORIZED` (`Issue #134`), `OCR dependency=NOT_APPROVED`, `P4-3B=BLOCKED`.
  - **Pending (미착수):** `packages/contracts`, `services/api`, `infra`, iOS 클라이언트, 서버 DB/인증 및 Release R8 활성화(`applicationId` 변경 포함 Play 스토어 출시 시점 검토).

## 현재 기준선

- 개발 기준 브랜치: `dev`
- 기준일: 2026-12-10
- current dev baseline: `1871cb3` 이후 `seedVersion 17` 반영 (PR #262~#264 및 2026-12-07/12-10 주간 공식 출처·대기열 승격 반영)
- 정본 CSV (`data/canonical/capital-area-military-benefits.csv`): `1,416`건 (23열 + `businessId`)
- Android 번들 시드 (`apps/android/app/src/main/assets/benefits.seed.json`, `benefits.seed.manifest.json`): `seedVersion: 17`, `1,330`건 (전부 `ACTIVE`; `PUBLIC_EVIDENCE` 996건 + `LOCAL_GOV` 334건)
- 지도 핀 커버리지: `1,314`건 (`98.8%`), 좌표 미확정 `16`건 (`1.2%`)
- 역사적 기준선:
  - Phase 1 code baseline: `97d6070113196e922fb76af7508314b6eda8e7b7` (PR #34, #36, #37, #39, #41, #42)
  - Phase 2 Task 6 merge baseline: `d43c00ee07b471a55ed7ece4abecc1dc242ed8ce` (Issue #43 / PR #50)
  - 2026-11-20 MVP baseline: `e013e3b980d25318c50941ec13778b961ec02d18` (PR #162, 정본 496건 / seedVersion 7 / 249건)

현재 코드/설정이 이 문서와 다르면 최신 `dev` 코드와 해당 Issue/PR을 우선합니다.

## Phase 4 P4-0 — Document Adapter Foundation

Issue #111의 P4-0 foundation은 PR #112로 `dev`에 병합됐다. reviewed HEAD `bc36bf6a7d9dc6024e5b44294d5667c162170487`가 위 dev baseline의 ancestor임을 확인했다.

- PDF signature / bounded HWPX ZIP marker 분류, original-byte immutable snapshot, synthetic `PDF_ROW` / `HWPX_ROW` index/unit/slice provenance와 locator bridge
- P4-0의 format recognition 자체는 parser 지원이 아니다. Native HWPX/PDF table parsing은 아래 후속 범위에서 추가하며 OCR은 미구현이다.
- `ProductionAction=NONE`, PDF/HWPX reuse capability `NONE`; canonical/seed/apps 변경 없음
- local data suite 57/57 및 Android unit/lint/debug build PASS
- [P4-0 handover](handover/2026-09-29-phase4-p4-0-document-adapter-foundation.md)

## Phase 4 P4-1 — HWPX Generic Adapter

Issue #113의 native ZIP/XML table-only adapter와 scoped 경로는 PR #114로 `dev`에 병합됐다. 위 최신 baseline에서 이 병합을 확인했다.

- trusted OPF manifest/spine과 section namespace, bounded ZIP, DTD/external entity 차단
- 단일 명시적 header와 unmerged semantic cells만 지원; paragraph-only, nested table/unsupported inline, positional guessing은 지원하지 않음
- original bytes → section/table/row/cell provenance → 기존 locator/binding/extraction/validation; claim method `SCOPED_HWPX_CELL`
- shared-source fetch 1 / package parse 1 / adapter reuse 1; PARTIAL observation의 semantic LOCATED/NOT_FOUND 차단
- local complete data suite 59/59 PASS; Android unit/lint/debug build PASS
- live official HWPX validation: `NOT_OBSERVED`; synthetic fixture는 실제 혜택 truth가 아님
- `ProductionAction=NONE`, HWPX incremental reuse capability `NONE`, dependency/protected paths 변경 없음
- [P4-1 handover](handover/2026-10-05-phase4-p4-1-hwpx-generic-adapter.md); 다음은 P4-2 PDF native adapter

Phase 4 전체는 COMPLETE가 아니다.

## Phase 4 P4-2B — Bounded PDF Native Adapter

Issue #117: isolated .NET 8 / locked PdfPig 0.1.16(승인된 Apache-2.0 dependency) → primitive glyph/vector projection → fixed ruled-grid validation → 기존 `PDF_ROW` document index / scoped pipeline을 구현했다. `SCOPED_PDF_CELL`, exact reviewed address/phone header aliases, run-context fetch 1 / native parse 1 / index 1 / reuse 1을 synthetic bytes로 검증했다.

- digital-text / page-local ruled-grid / 단일 명시적 header / unmerged mapped cells만 지원
- OCR, borderless inference, cross-page stitching, PDF POST_FETCH reuse는 지원하지 않음
- PARTIAL/FAILED/UNSUPPORTED의 semantic LOCATED/NOT_FOUND 및 claim 생성 차단
- local CI-order data suite 62/62 PASS, locked restore/build 및 Android unit/lint/debug build PASS
- current Suwon identity/layout control: `NOT_OBSERVED` (2026-10-05 공식 URL HTTP 302 → firewall warning, body 0 bytes). 과거 source/hash를 현재 evidence로 대체하지 않음. P4-2 closeout의 live-control applicability는 `NOT_APPLICABLE_SOURCE_UNAVAILABLE`로 기록하며, 이는 current Suwon layout PASS를 의미하지 않는다.
- `ProductionAction=NONE`, PDF/HWPX incremental capability `NONE`, canonical/seed/apps diff 0
- runtime/review HEAD `84a47fc77b55d2489c4811f2832a12fb22203a81`의 `verify-data` / `verify`는 SUCCESS, whole-branch review Critical 0 / Important 0. docs-only closeout HEAD도 두 CI job이 다시 SUCCESS여야 merge한다.
- P4-2 bounded native adapter는 구현/회귀 기준 COMPLETE이며 final docs-only exact-head CI 통과 후 merge-ready. Phase 4 전체는 COMPLETE가 아니다.
- [P4-2B handover](handover/2026-10-05-phase4-p4-2b-pdf-native-adapter.md); 다음은 P4-2B 병합 후 P4-3 OCR fallback

## Phase 4 P4-3A — OCR Technical Evaluation

- Technical evaluation: `REJECTED` (사용자 최종 판정, 2026-10-05).
- Windows portable Tesseract 5.5.3 supply, exact runtime/model identity 및 offline Korean OCR 실행은 성공했다. 그러나 bounded Gray/RGB matrix의 OCR 16회 / threshold 평가 80건은 모두 PARTIAL이었다.
- PSM 3/4/6 containment failure 및 PSM 11 동일 address cell 내부 정상 Korean word bbox overlap으로 usable positive가 0건이다. Exact-containment / overlapping-word rejection 및 confidence reject-only 정책은 완화하지 않았다.
- Task 4/5: `NOT_RUN_CORE_ACCEPTANCE_GATE_FAILED`; Windows/Ubuntu semantic determinism은 미검증이다.
- Product dependency: `NOT_APPROVED`; P4-3B: `BLOCKED`. 평가 harness는 production OCR adapter가 아니다.
- Phase 4: `NOT COMPLETE`. 다음 단계는 OCR fallback design 재검토이며, 다른 engine/model/crop/preprocessing/geometry 전략은 새 설계 승인 없이 진행하지 않는다.
- [P4-3A rejected handover](handover/2026-10-05-phase4-p4-3a-ocr-technical-evaluation.md)

## Phase 4 P4-3A2 — Same-cell Overlap Safety Evaluation

- Final technical verdict: `P4_3A2_REJECTED` (human approved); reason: `GATE_A_CONFIDENCE_REJECTED`.
- Selected same-cell overlap ratio `0.25`의 fixed safety controls는 PASS다. Clear Gray/RGB PSM11은 각각 40 words이며 2회 반복 동일; threshold 0만 COMPLETE / 2 technical rows이고 50/80/90/95는 PARTIAL이다.
- Original degraded는 grid COMPLETE이나 `FAILED / EMPTY_WORD_OUTPUT`, acceptance NOT_EVALUATED / confidence NOT_OBSERVED다. Confidence rejection 근거로 사용하지 않는다.
- 승인된 mild Gray 1개는 39 words, grid COMPLETE이며 threshold 0부터 CONFLICTING 2건으로 모든 fixed threshold가 PARTIAL이다. Confidence-only separation이 없어 selected confidence threshold는 없다.
- PSM3/4/6 containment failures 5/2/2 및 PARTIAL 유지. Historical `P4-3A = REJECTED`는 변경하지 않는다.
- Task 4/5: `NOT_RUN_GATE_A_FAILED`; Windows/Ubuntu determinism과 business isolation/resource/fault/multipage gates는 NOT_RUN. Android local: `NOT_RUN_EVALUATION_ONLY`.
- Product dependency: `NOT_APPROVED`; P4-3B: `BLOCKED`; P4-3 / Phase 4: `NOT COMPLETE`. 다음 단계는 별도 승인에 따른 OCR fallback design 재검토이며 추가 실험/구현은 시작하지 않는다.
- [P4-3A2 rejected handover](handover/2026-10-05-phase4-p4-3a2-overlap-safety-evaluation.md)

## Phase 4 P4-3 Redesign 2 — Structural Trust Evaluation

- Human-approved final verdict: `P4_3_REDESIGN2_REJECTED`; reason: `GATE_A2_TEXT_FIDELITY_REJECTED`.
- Gate A1: `GATE_A1_STRUCTURAL_PASS`, fixed same-cell overlap ratio `0.25`. Clear Gray/RGB PSM11 각각 40 words / structural COMPLETE / 2 technical rows이며 2회 반복 동일하다.
- Gate A2: Gray/RGB 모두 mandatory `6/8`, all-cell `8/12` MATCH. 필수 header `주소`가 `즈 ㅅ\n구수`, `전화번호`가 `전 화 번 호`로 재구성되어 fidelity에서 거절됐다. Auxiliary mismatch는 독립 rejection 원인이 아니다.
- Confidence는 `DIAGNOSTIC_ONLY_V1`이며 낮은 confidence 자체가 rejection 원인이 아니다. Physical provenance와 deterministic reconstruction만으로 OCR text fidelity는 입증되지 않았다.
- Gates B/C/D/E 및 Windows/Ubuntu determinism: `NOT_RUN_GATE_A2_FAILED`. Task 3~5는 실행하지 않았다.
- Product dependency: `NOT_APPROVED`; P4-3B: `BLOCKED`; `PRE_BUSINESS_TRUST_PASS = NO`; `ProductionAction=NONE`. P4-3 / Phase 4는 `NOT COMPLETE`다.
- Historical P4-3A / P4-3A2 rejection은 별도 cycle로 그대로 유지한다. 다음 단계는 **separately approved OCR strategy redesign**이며 closeout에서 새 전략을 선택하거나 구현하지 않는다.
- [Redesign 2 rejection handover](handover/2026-10-06-phase4-p4-3-redesign2-structural-trust-evaluation.md)

## Phase 2 closeout (2026-09-26)

Phase 2 Benefit Verification Core의 scoped HTML, MMA JSONP, XLSX 경로와 fixed representative closeout **evidence matrix**를 완료했다(Issue #92 / PR #93 merged). current-code fixed-12 live replay는 replayable raw capture가 없어 `NOT_RUN_NO_REPLAYABLE_RAW_CAPTURE`이며, Phase 2는 현재 구현된 source-family 경계 안에서 `COMPLETE`다.

최근 완료된 항목:

- scoped generic HTML path와 business-bound extraction
- DDC generic HTML live stall 진단/최적화: Issue #77 / PR #78
- early representative benefit validation: Issue #76 / PR #79
  - fixed 12-row source/failure-stratified sample 완료
  - GREEN / YELLOW / RED = 0 / 12 / 0
  - ENDED = 0
  - `ProductionAction != NONE` = 0
  - canonical / seed / apps write = 0
- MMA JSONP live compatibility 복구: Issue #80 / PR #81
  - live list 2,497 records
  - empty business-name rows 446 isolated from identity candidates
  - usable JSONP content units 2,051
  - live adapter status `COMPLETE`
  - shared-source fetch 1 / parse 1 / reuse 1
  - row 4/5 remain safely `NEEDS_VERIFICATION / YELLOW / NOT_FOUND`
  - final live parse observation approximately 41 seconds
- official attachment capability inventory: Issue #82 / PR #84
  - Suwon PDF: deterministic business identity observed, but no per-business validity/detail columns
  - Yangju XLSX: deterministic business row binding observed for 가마골 백숙; 거석골 absent from observed workbook without ENDED inference
  - primary next capability selected: XLSX row/cell provenance
  - verdict: `APPROVAL_REQUIRED` because scoped physical provenance contract needs a minimal XLSX extension
- XLSX row/cell provenance and run-context reuse: Issues #88/#90, PRs #89/#91
  - raw workbook bytes, exact sheet/row/cell references, ZIP/XML fail-closed validation
  - one fetch/parse per shared attachment run; validated index reuse adds no per-business workbook hash or ZIP/XML parse
  - Yangju committed control: 가마골 백숙 is LOCATED/STRONG/VALIDATED; 거석골 absence is COMPLETE/NOT_FOUND only, never ENDED
- Phase 2 closeout: Issue #92
  - fixed rows `2, 4, 5, 22, 74, 75, 118, 119, 139, 280, 337, 338`; no sample substitution
  - completion evidence combines prior authoritative fixed-12 bounded live evidence, Issue #80 / PR #81 MMA post-fix live validation, the committed Yangju XLSX artifact, and current HTML / JSONP / XLSX deterministic regressions
  - observed real-source GREEN rows = `0`; GREEN human audit = `NOT_APPLICABLE`, not a positive audit
  - current deterministic controls: false ENDED / cross-business leakage / hard-conflict bypass / `ProductionAction != NONE` / protected-path writes = `0`

현재 확인된 주요 Phase 2 병목:

- DDC: row-scoped benefit extraction은 가능하지만 individual currentness evidence가 부족함
- MMA: live compatibility는 복구됐지만 일부 canonical businesses는 current official list에서 safe identity를 찾지 못함
- XLSX: workbook-level observation is not individual currentness; the positive control has a validated benefit-description cell but no invented lifecycle claim
- PDF: bounded native ruled-grid adapter가 구현되었고 현재 PR #118 closeout 단계다. OCR/borderless/general PDF는 여전히 미지원이다.
- long heterogeneous live batch의 transport latency/retry/isolation은 별도 operational concern이며 현재 source adapter issue와 섞지 않음

Phase 3 snapshot/history는 P3-0~P3-7까지 `dev`에 병합됐고 bounded closeout을 완료했다. PDF/HWP/OCR, SNS/blog strong-evidence expansion, general discovery, periodic execution은 later phases로 남는다.

## Phase 1 상태

**Phase 1 POI Verification Core / Shadow Mode의 구현과 validation은 완료 상태다.** Phase 1은 canonical이나 Android seed를 자동 수정하지 않으며, GREEN도 automatic production approval이 아니다.

Phase 1 closeout evidence와 남은 위험은 [`docs/handover/2026-09-24-phase1-poi-shadow-validation.md`](handover/2026-09-24-phase1-poi-shadow-validation.md)에 기록했다.

### 구현 범위

```text
Canonical business row
        ↓
Normalization / Business Identity
        ↓
Adaptive POI Query
        ↓
Candidate Collection / Dedup
        ↓
Hard Constraint Matching
        ↓
GREEN / YELLOW / RED
        ↓
Review artifact + Metrics
```

- A는 `NormalizedBusiness`를 제공한다.
- B는 `PoiDiscoveryBatch`와 candidate/query evidence를 제공한다.
- C는 `PoiMatchResult`와 reason/conflict/evidence를 제공한다.
- Integration Shadow runner는 row report, summary, CandidateDiagnosticJson을 생성한다.
- `PoiMatchResult.ProductionAction`은 Phase 1에서 항상 `NONE`이다.

### Operational validation 결과

2026-09-24 initial smoke:

- 6 rows, 23 provider queries
- `PARTIAL` / `FAILED`: 0
- GREEN / YELLOW / RED: 2 / 2 / 2

2026-09-24 representative sample:

- 24 rows, 100 provider queries, 72 artifacts
- discovery/evaluation `COMPLETE`: 24 / 24
- `ProductionAction=NONE`: 24 / 24
- canonical / seed / apps diff: 0
- Sample A unresolved workload: GREEN / YELLOW / RED = 5 / 7 / 6
- Sample B positive controls: GREEN / YELLOW / RED = 3 / 3 / 0, candidate discovery = 6 / 6

Sample A GREEN human audit은 5 SUPPORTED, 0 AMBIGUOUS, 0 CONFLICT였다. 이 표본 관측치는 전체 population precision이나 혜택 유효성 판단이 아니다.

## Phase 2 Benefit Verification Core 상태

Phase 2 provider-neutral Core는 Contract, existing-source fetch/qualification/binding, scoped evidence extraction/validation, claim comparison/evaluation, and shadow integration을 구현했고 closeout gate를 통과했다. 범위는 현재 구현된 official HTML, MMA JSONP, XLSX source families로 한정된다.

현재 흐름:

```text
Canonical benefit row
        ↓
Existing official source first
        ↓
Officiality + Business Binding
        ↓
Evidence Extraction / Validation
        ↓
Claim Comparison
        ↓
BenefitState / ReviewClass
        ↓
Shadow review artifact
```

Task 7 Golden fixture는 real source-cited historical provenance와 synthetic algorithm fixture를 분리한다. historical release evidence는 현재 `ACTIVE` truth로 자동 승격하지 않으며, source/binding conflict fixture는 silent GREEN을 허용하지 않는다. Issue #92 closeout은 fixed 12-row evidence matrix, scoped HTML/MMA JSONP/XLSX regressions, and committed Yangju live-control artifact를 함께 검증한다; it does not replay all 12 rows through current code.

2026-09-24 existing-source live smoke는 canonical에 이미 저장된 공식 URL 5건을 source-stratified로 직접 fetch했다.

- fetch COMPLETE: 5 / 5
- VERIFIED_OFFICIAL: 5 / 5
- NEEDS_VERIFICATION: 5 / 5
- GREEN / YELLOW / RED: 0 / 4 / 1
- `ENDED`: 0
- external requests: 5
- `ProductionAction=NONE`: 5 / 5

이 smoke는 population 정확도 측정이 아니라 fail-closed operational validation이다. DDC sample은 structured extraction은 COMPLETE였지만 복수 업소 claim이 한 row 비교에 함께 들어가 `SOURCE_CONFLICT + RED`가 발생했다. 안전성은 유지됐지만 향후 adapter에서 business-bound row-scoped extraction이 필요하다.

### 완료 경계와 아직 구현하지 않은 범위

- general official-source discovery/search provider
- LLM provider/model/SDK
- PDF text extraction capability/dependency
- OCR/HWP pipeline
- full 247 hold workload validation
- periodic execution (Phase 3 file history persistence는 별도로 구현됨)

이들은 현재 Phase 2 Core closeout의 blocker가 아니다. full 247-row validation is `NOT_RUN`, and future real-source GREEN은 그 row가 human audit을 통과하기 전까지 production approval을 받을 수 없다.

## Phase 3 Snapshot / Incremental Change Detection 상태

- P3-0 `businessId`: PR #96 merged
- P3-1/P3-2 History contracts, fingerprints, file store, dedup, rebuild, CAS: PR #98 merged
- P3-3 Benefit history: PR #100 merged; P3-4 post-fetch reuse: PR #102 merged
- P3-5 Location history: PR #104 merged; P3-6 matcher reuse: PR #106 merged
- P3-7 pure ReviewItem routing, COMMITTED read-only audit scanner, A/B/C representative matrix: PR #108 merged; Issue #107 completed
- 2026-09-28 local gates: data scripts 56/56 PASS; Android unit 99 tests (0 failures/errors, 1 skipped), lint 0 errors/25 warnings, debug build PASS; protected paths unchanged
- Bounded Phase 3 closeout status: `COMPLETE`. PR #108 final HEAD와 merge commit `d40e479b2f9e2b39839f338ef11259f126840460`의 post-merge CI run #209에서 `verify-data`와 `verify`가 모두 성공했고 parent Issue #94도 completed 상태다.

근거와 20개 parent gate는 [Phase 3 closeout handover](handover/2026-09-27-phase3-snapshot-incremental-closeout.md)에 기록한다. 이는 full 496-row current-state validation이나 periodic scheduler, provider-fetch reduction, automatic closure/ending, production auto-write, DB persistence를 포함하지 않는다.

## 안전 경계

- Contract v1은 A/B/C가 읽기 전용으로 사용한다.
- POI identity/location evidence는 군인 혜택의 현재 유효성 근거가 아니다.
- GREEN은 fast-review candidate일 뿐 모든 row는 final human approval 대상이다.
- RED는 폐업, 업체 부재, 혜택 종료를 뜻하지 않는다.
- operational observation은 실행 시점의 provider 결과이며 canonical 변경 권한을 만들지 않는다.

## 다음 액션

1. Issue `#252` 원격 브랜치/Draft PR 조율 후 `feat/android-remote-seed-ota`(`938bbff`) 통합·`-PmilimapRemoteSeedEnabled` 기본값 전환 확정 및 `dev` 병합을 진행한다.
2. 저장소 소유자(`@jelleoo`)의 `public-benefit-seed` GitHub Environment 및 전용 Cloudflare 시크릿 설정 후 `deploy-public-benefit-seed.yml`에 `environment: public-benefit-seed`를 재연결한다.
3. PDF/HWP/OCR, SNS/blog, and general discovery는 source-expansion issue로 별도 판단한다.
4. 모든 후속 Phase에서도 `ProductionAction=NONE`, canonical/seed automatic write 금지, and GREEN human approval requirement를 유지한다.

장기 개발 방향은 [`docs/roadmap.md`](roadmap.md)를 확인한다.
