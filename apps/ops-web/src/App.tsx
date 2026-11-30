import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  ClipboardCheck,
  Clock,
  Download,
  ExternalLink,
  FlaskConical,
  RefreshCw,
  ShieldCheck,
  Upload,
} from 'lucide-react';
import type { DriftCheckEntry } from './components/DriftReviewPanel';
import { LedgerExportModal } from './components/LedgerExportModal';
import { OverviewView, type QueueSourceTab, type QueueTargetFilter } from './components/OverviewView';
import { ReviewQueueView, itemUniqueKey } from './components/ReviewQueueView';
import { Badge, Button } from './components/ui/primitives';
import { formatKstDateTime, getKstRefreshMeta, getPrimaryRefreshTimestamp } from './lib/dateFormat';
import { createDemoSnapshot } from './lib/demoSnapshot';
import {
  fetchRefreshStatus,
  hasActiveWorkflow,
  MANUAL_WORKFLOW_URLS,
  triggerOpsRefresh,
  type RefreshPhase,
  type RefreshScope,
  type RefreshStatusResponse,
  type WorkflowKey,
} from './lib/opsRefreshClient';
import { parseUploadedOpsJson } from './lib/snapshotParser';
import type {
  BenefitReleaseApprovalRecord,
  OpsDashboardSnapshot,
  ReviewDomain,
} from './types/ops';

type ActiveTab = 'overview' | 'review-queue';

const STORAGE_RECORDS_KEY = 'milimap_ops_approval_records_v1';
const STORAGE_APPROVER_KEY = 'milimap_ops_approver_v1';
const STORAGE_DRIFT_CHECKS_KEY = 'milimap_ops_drift_checks_v1';
const REFRESH_POLL_INTERVAL_MS = 10_000;
const REFRESH_POLL_TIMEOUT_MS = 10 * 60_000;
const REFRESH_NEW_RUN_GRACE_MS = 35_000;
const SNAPSHOT_RELOAD_ATTEMPTS = 5;
const SNAPSHOT_RELOAD_DELAY_MS = 3_000;

interface RefreshBannerState {
  tone: 'info' | 'success' | 'warning' | 'error';
  text: string;
  showManualLinks?: boolean;
}

async function fetchServerSnapshot(): Promise<OpsDashboardSnapshot | null> {
  const resp = await fetch('/ops-snapshot.json', { cache: 'no-store' });
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const text = await resp.text();
  const parsed = parseUploadedOpsJson(text);
  return parsed.kind === 'snapshot' ? parsed.data : null;
}

function waitMs(ms: number): Promise<void> {
  return new Promise((resolve) => {
    window.setTimeout(resolve, ms);
  });
}

const FALLBACK_MANIFEST = {
  manifestVersion: 1,
  seedName: 'benefits',
  seedVersion: 14,
  hashAlgorithm: 'SHA-256-LF-UTF8',
  generatedAt: '2026-11-23T11:22:09Z',
  canonicalCsvSha256: '',
  totalCount: 1018,
  exactPinCount: 998,
  unconfirmedCoordinateCount: 20,
  seedSha256: '',
  manualSeedCount: 0,
  manualSeedSha256: '',
};

export function App() {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const dragDepthRef = useRef(0);
  const [activeTab, setActiveTab] = useState<ActiveTab>('overview');
  const [queueSource, setQueueSource] = useState<QueueSourceTab>('drift');
  const [bucketFilter, setBucketFilter] = useState<QueueTargetFilter>('ATTENTION');
  const [domainFilter, setDomainFilter] = useState<'ALL' | ReviewDomain>('ALL');
  const [draftStatusFilter, setDraftStatusFilter] = useState<'ALL' | 'PENDING' | 'DRAFTED'>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedKey, setSelectedKey] = useState<string | null>(null);

  const [snapshot, setSnapshot] = useState<OpsDashboardSnapshot>({
    ContractType: 'OpsDashboardSnapshot',
    ContractVersion: 1,
    GeneratedAtUtc: '',
    ProductionAction: 'NONE',
    SeedBaseline: FALLBACK_MANIFEST,
    WeeklyDrift: null,
    ReviewQueue: null,
    CanonicalBacklog: null,
  });
  const [isDemo, setIsDemo] = useState(false);
  const [uploadNotice, setUploadNotice] = useState<{ tone: 'info' | 'error'; text: string } | null>(null);
  const [refreshStatus, setRefreshStatus] = useState<RefreshStatusResponse | null>(null);
  const [refreshPhase, setRefreshPhase] = useState<RefreshPhase>('idle');
  const [refreshBanner, setRefreshBanner] = useState<RefreshBannerState | null>(null);
  const pollTimerRef = useRef<number | null>(null);
  const isMountedRef = useRef(true);
  const [isDragOver, setIsDragOver] = useState(false);
  const [exportModalOpen, setExportModalOpen] = useState(false);
  const [now, setNow] = useState<Date>(() => new Date());

  const [recordsByBusinessId, setRecordsByBusinessId] = useState<Record<string, BenefitReleaseApprovalRecord>>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_RECORDS_KEY);
      if (!raw) return {};
      const parsed: unknown = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
      const safe: Record<string, BenefitReleaseApprovalRecord> = {};
      for (const [k, v] of Object.entries(parsed)) {
        if (v && typeof v === 'object' && !Array.isArray(v) && typeof (v as { businessId?: unknown }).businessId === 'string') {
          safe[k] = v as BenefitReleaseApprovalRecord;
        }
      }
      return safe;
    } catch {
      return {};
    }
  });
  const [defaultApprover, setDefaultApprover] = useState<string>(() => {
    try {
      return localStorage.getItem(STORAGE_APPROVER_KEY) ?? '';
    } catch {
      return '';
    }
  });
  const [checksById, setChecksById] = useState<Record<string, DriftCheckEntry>>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_DRIFT_CHECKS_KEY);
      if (!raw) return {};
      const parsed: unknown = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
      const safe: Record<string, DriftCheckEntry> = {};
      for (const [k, v] of Object.entries(parsed)) {
        if (v && typeof v === 'object' && !Array.isArray(v) && typeof (v as { checked?: unknown }).checked === 'boolean') {
          safe[k] = v as DriftCheckEntry;
        }
      }
      return safe;
    } catch {
      return {};
    }
  });

  const clearPollTimer = useCallback(() => {
    if (pollTimerRef.current !== null) {
      window.clearTimeout(pollTimerRef.current);
      pollTimerRef.current = null;
    }
  }, []);

  const reloadSnapshotWithRetries = useCallback(
    async (baselineGeneratedAt: string): Promise<OpsDashboardSnapshot | null> => {
      let latestLoaded: OpsDashboardSnapshot | null = null;
      for (let attempt = 0; attempt < SNAPSHOT_RELOAD_ATTEMPTS; attempt += 1) {
        if (!isMountedRef.current) return null;
        try {
          const loaded = await fetchServerSnapshot();
          if (loaded) {
            latestLoaded = loaded;
            if (!baselineGeneratedAt || loaded.GeneratedAtUtc !== baselineGeneratedAt) {
              return loaded;
            }
          }
        } catch {
          // Retry briefly while Cloudflare Pages edge cache propagates.
        }
        if (attempt < SNAPSHOT_RELOAD_ATTEMPTS - 1) {
          await waitMs(SNAPSHOT_RELOAD_DELAY_MS);
        }
      }
      return latestLoaded;
    },
    [],
  );

  const startPollingWorkflows = useCallback(
    (
      targets: WorkflowKey[],
      baselineRunIds: Partial<Record<WorkflowKey, number | null>>,
      baselineGeneratedAt: string,
      startedAtMs: number,
      consecutiveErrors = 0,
    ) => {
      clearPollTimer();
      pollTimerRef.current = window.setTimeout(async () => {
        if (!isMountedRef.current) return;

        if (Date.now() - startedAtMs > REFRESH_POLL_TIMEOUT_MS) {
          setRefreshPhase('idle');
          setRefreshBanner({
            tone: 'warning',
            text: '갱신 작업이 예상보다 오래 걸리고 있습니다. GitHub Actions에서 진행 상태를 확인한 뒤 화면을 새로고침해 주세요.',
            showManualLinks: true,
          });
          return;
        }

        try {
          const latestStatus = await fetchRefreshStatus();
          if (!isMountedRef.current) return;
          setRefreshStatus(latestStatus);

          if (!latestStatus.available || !latestStatus.ok) {
            const nextErrors = consecutiveErrors + 1;
            if (nextErrors >= 3) {
              setRefreshPhase('idle');
              setRefreshBanner({
                tone: 'warning',
                text: '실행 상태 조회가 일시적으로 지연되고 있습니다. 아래 링크에서 진행 상태를 확인해 주세요.',
                showManualLinks: true,
              });
              return;
            }
            startPollingWorkflows(targets, baselineRunIds, baselineGeneratedAt, startedAtMs, nextErrors);
            return;
          }

          const elapsedMs = Date.now() - startedAtMs;
          const stillWaiting = targets.some((key) => {
            const run = latestStatus.workflows[key];
            if (run?.isActive) return true;
            const prevId = baselineRunIds[key] ?? null;
            const hasNewRun = run !== null && run.id !== prevId;
            return !hasNewRun && elapsedMs < REFRESH_NEW_RUN_GRACE_MS;
          });

          if (stillWaiting || hasActiveWorkflow(latestStatus)) {
            startPollingWorkflows(targets, baselineRunIds, baselineGeneratedAt, startedAtMs, 0);
            return;
          }

          setRefreshPhase('reloading');
          const updatedSnapshot = await reloadSnapshotWithRetries(baselineGeneratedAt);
          if (!isMountedRef.current) return;

          if (updatedSnapshot) {
            setSnapshot(updatedSnapshot);
            setIsDemo(false);
            setSelectedKey(null);
          }
          setNow(new Date());
          setRefreshPhase('idle');

          const failedTarget = targets.some((key) => {
            const conclusion = latestStatus.workflows[key]?.conclusion;
            return conclusion === 'failure' || conclusion === 'timed_out';
          });
          if (failedTarget) {
            setRefreshBanner({
              tone: 'warning',
              text: '즉시 갱신이 완료되었으나 일부 작업에 실패 기록이 있습니다. 아래 실행 로그와 점검 결과를 확인해 주세요.',
              showManualLinks: true,
            });
          } else {
            const stamp = updatedSnapshot?.GeneratedAtUtc
              ? ` (${formatKstDateTime(updatedSnapshot.GeneratedAtUtc, { compact: true })})`
              : '';
            setRefreshBanner({
              tone: 'success',
              text: `즉시 갱신이 완료되어 최신 데이터를 화면에 반영했습니다${stamp}.`,
            });
          }
        } catch {
          if (!isMountedRef.current) return;
          const nextErrors = consecutiveErrors + 1;
          if (nextErrors >= 3) {
            setRefreshPhase('idle');
            setRefreshBanner({
              tone: 'warning',
              text: '갱신 상태 확인 중 통신 오류가 발생했습니다. 잠시 후 화면 새로고침으로 확인해 주세요.',
              showManualLinks: true,
            });
            return;
          }
          startPollingWorkflows(targets, baselineRunIds, baselineGeneratedAt, startedAtMs, nextErrors);
        }
      }, REFRESH_POLL_INTERVAL_MS);
    },
    [clearPollTimer, reloadSnapshotWithRetries],
  );

  useEffect(() => {
    isMountedRef.current = true;
    let active = true;

    fetchServerSnapshot()
      .then((loaded) => {
        if (active && loaded) {
          setSnapshot(loaded);
        }
      })
      .catch(() => {
        // Fallback baseline already initialized cleanly.
      });

    fetchRefreshStatus()
      .then((status) => {
        if (!active) return;
        setRefreshStatus(status);
        if (status.available && hasActiveWorkflow(status)) {
          const activeTargets: WorkflowKey[] = (['ops', 'seed'] as WorkflowKey[]).filter(
            (key) => status.workflows[key]?.isActive,
          );
          if (activeTargets.length > 0) {
            setRefreshPhase('running');
            setRefreshBanner({
              tone: 'info',
              text: '현재 GitHub Actions에서 데이터 갱신이 진행 중입니다. 완료되면 최신 데이터를 자동으로 반영합니다.',
            });
            startPollingWorkflows(activeTargets, {}, '', Date.now());
          }
        }
      })
      .catch(() => {
        // Refresh status endpoint is optional in local Vite preview.
      });

    return () => {
      active = false;
      isMountedRef.current = false;
      clearPollTimer();
    };
  }, [clearPollTimer, startPollingWorkflows]);

  useEffect(() => {
    const timerId = window.setInterval(() => {
      setNow(new Date());
    }, 60_000);
    return () => {
      window.clearInterval(timerId);
    };
  }, []);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_RECORDS_KEY, JSON.stringify(recordsByBusinessId));
    } catch {
      // Ignore storage errors.
    }
  }, [recordsByBusinessId]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_APPROVER_KEY, defaultApprover);
    } catch {
      // Ignore storage errors.
    }
  }, [defaultApprover]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_DRIFT_CHECKS_KEY, JSON.stringify(checksById));
    } catch {
      // Ignore storage errors.
    }
  }, [checksById]);

  const displayedSnapshot = useMemo(
    () => (isDemo ? createDemoSnapshot(snapshot.SeedBaseline) : snapshot),
    [isDemo, snapshot],
  );
  const primaryRefreshIso = useMemo(
    () => getPrimaryRefreshTimestamp(displayedSnapshot),
    [displayedSnapshot],
  );
  const headerRefreshMeta = useMemo(
    () => getKstRefreshMeta(primaryRefreshIso, now),
    [primaryRefreshIso, now],
  );

  const driftReviewItems = displayedSnapshot.WeeklyDrift?.reviewItems ?? [];
  const newCandidates = displayedSnapshot.WeeklyDrift?.newCandidates ?? [];
  const canonicalBacklog = displayedSnapshot.CanonicalBacklog ?? null;
  const reviewItems = displayedSnapshot.ReviewQueue?.Items ?? [];
  const phase5AttentionCount =
    (displayedSnapshot.ReviewQueue?.Summary.DomainReviewCount ?? 0) +
    (displayedSnapshot.ReviewQueue?.Summary.DiagnosticHoldCount ?? 0);
  const attentionCount =
    driftReviewItems.length +
    (canonicalBacklog?.Summary.TotalBacklogCount ?? 0) +
    phase5AttentionCount;
  const draftedRecords = useMemo(() => Object.values(recordsByBusinessId), [recordsByBusinessId]);
  const localCheckedCount = useMemo(() => {
    const activeIds = new Set<string>([
      ...driftReviewItems.map((item) => item.id),
      ...(canonicalBacklog?.Items ?? []).map((item) => item.id),
    ]);
    return Object.entries(checksById).filter(([id, entry]) => entry.checked && activeIds.has(id)).length;
  }, [checksById, driftReviewItems, canonicalBacklog]);

  const handleOpenQueue = (filter: QueueTargetFilter, preferredSource?: QueueSourceTab) => {
    const targetSource: QueueSourceTab =
      preferredSource ??
      (driftReviewItems.length > 0
        ? 'drift'
        : (canonicalBacklog?.Summary.TotalBacklogCount ?? 0) > 0
          ? 'backlog'
          : phase5AttentionCount > 0
            ? 'phase5'
            : newCandidates.length > 0
              ? 'new-candidates'
              : 'drift');
    setQueueSource(targetSource);
    setBucketFilter(filter);
    setSelectedKey(null);
    setActiveTab('review-queue');
  };

  const handleFiles = async (files: FileList | null) => {
    if (!files || files.length === 0) return;
    try {
      const messages: string[] = [];
      for (const file of Array.from(files)) {
        const text = await file.text();
        const parsed = parseUploadedOpsJson(text);
        if (parsed.kind === 'snapshot') {
          setSnapshot(parsed.data);
          setIsDemo(false);
          setSelectedKey(null);
          messages.push(`통합 리포트(${file.name})를 불러왔습니다.`);
        } else if (parsed.kind === 'review-queue') {
          setSnapshot((prev) => ({ ...prev, ReviewQueue: parsed.data }));
          setIsDemo(false);
          setSelectedKey(null);
          messages.push(`심층 검증 리포트(${parsed.data.Summary.ExportedItemCount}건)를 불러왔습니다.`);
        } else if (parsed.kind === 'weekly-drift') {
          setSnapshot((prev) => ({ ...prev, WeeklyDrift: parsed.data }));
          setIsDemo(false);
          messages.push(`공식 출처 점검 파일(${parsed.data.sources.length}곳)을 불러왔습니다.`);
        } else if (parsed.kind === 'approval-ledger') {
          const nextMap: Record<string, BenefitReleaseApprovalRecord> = {};
          for (const rec of parsed.data.Records) {
            nextMap[rec.businessId] = rec;
          }
          setRecordsByBusinessId(nextMap);
          messages.push(`기존 승인 파일(${parsed.data.Records.length}건)을 불러왔습니다.`);
        }
      }
      setUploadNotice({ tone: 'info', text: messages.join(' ') });
    } catch (err) {
      setUploadNotice({
        tone: 'error',
        text: err instanceof Error ? err.message : '파일을 읽을 수 없습니다.',
      });
    } finally {
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleSaveRecord = (record: BenefitReleaseApprovalRecord, approverName: string) => {
    setRecordsByBusinessId((prev) => ({ ...prev, [record.businessId]: record }));
    if (approverName) setDefaultApprover(approverName);
  };

  const handleDeleteRecord = (businessId: string) => {
    setRecordsByBusinessId((prev) => {
      const next = { ...prev };
      delete next[businessId];
      return next;
    });
  };

  const handleAttachLocationObservation = (businessId: string, locationObservationId: string) => {
    setRecordsByBusinessId((prev) => {
      const target = prev[businessId];
      if (!target) return prev;
      return {
        ...prev,
        [businessId]: {
          ...target,
          locationObservationId,
        },
      };
    });
  };

  const handleSaveCheck = (id: string, entry: DriftCheckEntry) => {
    setChecksById((prev) => ({ ...prev, [id]: entry }));
  };

  const handleClearCheck = (id: string) => {
    setChecksById((prev) => {
      const next = { ...prev };
      delete next[id];
      return next;
    });
  };

  const handleReloadSnapshotOnly = async () => {
    if (refreshPhase !== 'idle') return;
    setRefreshPhase('reloading');
    try {
      const loaded = await fetchServerSnapshot();
      if (!isMountedRef.current) return;
      if (loaded) {
        setSnapshot(loaded);
        setIsDemo(false);
        setSelectedKey(null);
        setNow(new Date());
        setRefreshBanner({
          tone: 'info',
          text: `저장된 최신 스냅샷을 다시 불러왔습니다 (${formatKstDateTime(loaded.GeneratedAtUtc, { compact: true })}).`,
        });
      }
      const status = await fetchRefreshStatus().catch(() => null);
      if (isMountedRef.current && status?.available) {
        setRefreshStatus(status);
      }
    } catch {
      if (!isMountedRef.current) return;
      setRefreshBanner({
        tone: 'error',
        text: '스냅샷 파일을 다시 불러오지 못했습니다.',
      });
    } finally {
      if (isMountedRef.current) {
        setRefreshPhase('idle');
      }
    }
  };

  const handleTriggerRefresh = async (scope: RefreshScope = 'all') => {
    if (refreshPhase !== 'idle') return;
    const baselineGeneratedAt = snapshot.GeneratedAtUtc;
    setRefreshPhase('triggering');
    setRefreshBanner({
      tone: 'info',
      text: '공식 출처 점검(대시보드)과 승인된 앱 시드 공개 배포 검증을 요청하고 있습니다...',
    });

    try {
      const result = await triggerOpsRefresh(scope);
      if (!isMountedRef.current) return;

      setRefreshStatus({
        available: result.available,
        ok: result.ok,
        configured: result.configured,
        checkedAtUtc: result.checkedAtUtc ?? new Date().toISOString(),
        inProgress: result.triggered.length > 0 || result.alreadyRunning.length > 0,
        workflows: result.workflows,
        manualUrls: result.manualUrls,
        code: result.code,
        message: result.message,
      });

      if (!result.available || result.code === 'NOT_CONFIGURED' || !result.ok) {
        setRefreshPhase('idle');
        setRefreshBanner({
          tone: result.code === 'NOT_CONFIGURED' || !result.available ? 'warning' : 'error',
          text:
            result.message ??
            '즉시 갱신 요청에 실패했습니다. 아래 GitHub Actions 링크에서 수동 실행할 수 있습니다.',
          showManualLinks: true,
        });
        return;
      }

      const activeTargets: WorkflowKey[] = [...new Set([...result.triggered, ...result.alreadyRunning])];
      if (activeTargets.length === 0) {
        setRefreshPhase('idle');
        setRefreshBanner({
          tone: 'warning',
          text: '실행할 갱신 작업이 없습니다. GitHub Actions 상태를 확인해 주세요.',
          showManualLinks: true,
        });
        return;
      }

      const baselineRunIds: Partial<Record<WorkflowKey, number | null>> = {
        ops: result.workflows.ops?.id ?? null,
        seed: result.workflows.seed?.id ?? null,
      };

      const partialFailureNote =
        result.failed.length > 0
          ? ` (일부 요청 실패: ${result.failed.map((f) => f.workflow).join(', ')})`
          : '';
      const alreadyNote =
        result.alreadyRunning.length > 0 && result.triggered.length === 0
          ? '이미 실행 중인 갱신 작업이 있어 완료될 때까지 대기합니다. '
          : '즉시 갱신을 시작했습니다. ';

      setRefreshPhase('running');
      setRefreshBanner({
        tone: 'info',
        text: `${alreadyNote}공식 출처 점검과 앱 시드 검증이 끝나면 화면이 자동으로 새로고침됩니다 (보통 1~2분 소요).${partialFailureNote}`,
      });
      startPollingWorkflows(activeTargets, baselineRunIds, baselineGeneratedAt, Date.now());
    } catch {
      if (!isMountedRef.current) return;
      setRefreshPhase('idle');
      setRefreshBanner({
        tone: 'error',
        text: '갱신 요청 중 네트워크 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.',
        showManualLinks: true,
      });
    }
  };

  return (
    <div
      className="min-h-screen bg-slate-50 text-slate-900"
      onDragEnter={(e) => {
        e.preventDefault();
        dragDepthRef.current += 1;
        setIsDragOver(true);
      }}
      onDragOver={(e) => {
        e.preventDefault();
      }}
      onDragLeave={() => {
        dragDepthRef.current = Math.max(0, dragDepthRef.current - 1);
        if (dragDepthRef.current === 0) {
          setIsDragOver(false);
        }
      }}
      onDrop={(e) => {
        e.preventDefault();
        dragDepthRef.current = 0;
        setIsDragOver(false);
        void handleFiles(e.dataTransfer.files);
      }}
    >
      {isDragOver && (
        <div className="pointer-events-none fixed inset-0 z-50 flex items-center justify-center border-4 border-dashed border-amber-500 bg-slate-900/35 backdrop-blur-[1px]">
          <div className="rounded-xl bg-white px-6 py-4 text-sm font-semibold text-slate-900 shadow-lg">
            여기에 JSON 리포트 파일을 놓으면 관리자 화면에 바로 반영됩니다
          </div>
        </div>
      )}

      <input
        ref={fileInputRef}
        type="file"
        accept=".json,application/json"
        multiple
        className="hidden"
        onChange={(e) => void handleFiles(e.target.files)}
      />

      <div className="flex min-h-screen flex-col lg:flex-row">
        <aside className="w-full shrink-0 border-b border-slate-200 bg-white lg:w-64 lg:border-r lg:border-b-0">
          <div className="flex h-full flex-col justify-between p-4">
            <div className="space-y-5">
              <div className="space-y-2 border-b border-slate-100 pb-4">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold tracking-tight text-slate-900">MILIMAP 관리자</span>
                  <Badge tone="dark">개발자 전용</Badge>
                </div>
                <p className="text-xs text-slate-500">혜택 데이터 자동 점검 · 수동 확인</p>
                <div className="inline-flex items-center gap-1 rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-[10px] font-medium text-slate-600">
                  <ShieldCheck className="h-3 w-3 text-emerald-700" />
                  자동 수정 차단 (사람 확인 후 반영)
                </div>
              </div>

              <nav className="space-y-1">
                <button
                  type="button"
                  onClick={() => setActiveTab('overview')}
                  className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition cursor-pointer ${
                    activeTab === 'overview'
                      ? 'bg-slate-900 text-white'
                      : 'text-slate-700 hover:bg-slate-100'
                  }`}
                >
                  <span className="flex items-center gap-2">
                    <Activity className="h-4 w-4" />
                    전체 현황
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => handleOpenQueue(attentionCount > 0 ? 'ATTENTION' : 'ALL')}
                  className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition cursor-pointer ${
                    activeTab === 'review-queue'
                      ? 'bg-slate-900 text-white'
                      : 'text-slate-700 hover:bg-slate-100'
                  }`}
                >
                  <span className="flex items-center gap-2">
                    <ClipboardCheck className="h-4 w-4" />
                    확인할 데이터
                  </span>
                  {attentionCount > 0 && (
                    <span
                      className={`tabular-nums rounded-md px-1.5 py-0.5 text-xs font-semibold ${
                        activeTab === 'review-queue'
                          ? 'bg-amber-500 text-white'
                          : 'bg-amber-100 text-amber-900'
                      }`}
                    >
                      {attentionCount}
                    </span>
                  )}
                </button>
              </nav>
            </div>

            <div className="mt-6 space-y-2 border-t border-slate-100 pt-4 text-[11px] text-slate-500">
              <div>앱 반영 데이터: v{displayedSnapshot.SeedBaseline.seedVersion} ({displayedSnapshot.SeedBaseline.totalCount.toLocaleString()}곳)</div>
              <div>자동 변경 차단 · 직접 확인 필수</div>
            </div>
          </div>
        </aside>

        <div className="flex min-w-0 flex-1 flex-col">
          <header className="sticky top-0 z-20 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-white/95 px-6 py-3 backdrop-blur-xs">
            <div>
              <h1 className="text-base font-semibold text-slate-900">
                {activeTab === 'overview' ? '데이터 자동화 전체 현황' : '직접 확인할 데이터 목록'}
              </h1>
              <p className="text-xs text-slate-500">
                {isDemo
                  ? '예시 화면 미리보기 중'
                  : displayedSnapshot.WeeklyDrift && displayedSnapshot.ReviewQueue
                    ? '공식 사이트 자동 점검 + 심층 검증 리포트 모두 연결됨'
                    : displayedSnapshot.WeeklyDrift
                      ? '공식 사이트 자동 점검 + 미배포 정본 백로그 연결됨'
                      : displayedSnapshot.CanonicalBacklog
                        ? '앱 기준선 + 미배포 정본 백로그 로드됨'
                        : '앱 기본 데이터 기준선 로드됨'}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <div
                className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs text-slate-700"
                title={
                  headerRefreshMeta.valid
                    ? `${headerRefreshMeta.formattedFull} (UTC: ${headerRefreshMeta.utcIso})`
                    : '갱신 시각 기록 없음'
                }
              >
                <Clock className="h-3.5 w-3.5 shrink-0 text-slate-500" />
                <span className="text-slate-500">최근 갱신</span>
                <span className="tabular-nums font-semibold text-slate-900">
                  {headerRefreshMeta.formattedCompact}
                </span>
                <Badge tone={isDemo ? 'blue' : headerRefreshMeta.badgeTone}>
                  {isDemo ? '예시 데이터' : headerRefreshMeta.badgeLabel}
                </Badge>
              </div>
              <Button
                variant="primary"
                size="sm"
                disabled={refreshPhase !== 'idle'}
                onClick={() => void handleTriggerRefresh('all')}
                title="공식 출처 4곳 즉시 점검 후 대시보드를 갱신하고, dev에 승인된 최신 앱 시드 공개 배포를 함께 검증·반영합니다."
              >
                <RefreshCw className={`h-3.5 w-3.5 ${refreshPhase !== 'idle' ? 'animate-spin' : ''}`} />
                {refreshPhase === 'triggering'
                  ? '갱신 요청 중...'
                  : refreshPhase === 'running'
                    ? '갱신 실행 중...'
                    : refreshPhase === 'reloading'
                      ? '화면 반영 중...'
                      : '지금 갱신'}
              </Button>
              <Button
                variant={isDemo ? 'primary' : 'outline'}
                size="sm"
                onClick={() => setIsDemo((prev) => !prev)}
              >
                <FlaskConical className="h-3.5 w-3.5" />
                {isDemo ? '예시 화면 끄기' : '예시 화면 보기'}
              </Button>
              <Button variant="outline" size="sm" onClick={() => fileInputRef.current?.click()}>
                <Upload className="h-3.5 w-3.5" />
                리포트 파일 올리기
              </Button>
              <Button size="sm" onClick={() => setExportModalOpen(true)}>
                <Download className="h-3.5 w-3.5" />
                승인 파일 저장 ({draftedRecords.length})
              </Button>
            </div>
          </header>

          <main className="flex-1 p-6">
            {refreshBanner && (
              <div
                className={`mb-4 flex flex-wrap items-center justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs ${
                  refreshBanner.tone === 'error'
                    ? 'border-red-300 bg-red-50 text-red-900'
                    : refreshBanner.tone === 'warning'
                      ? 'border-amber-300 bg-amber-50 text-amber-950'
                      : refreshBanner.tone === 'success'
                        ? 'border-emerald-300 bg-emerald-50 text-emerald-950'
                        : 'border-blue-200 bg-blue-50 text-blue-900'
                }`}
              >
                <div className="flex flex-wrap items-center gap-2">
                  <span>{refreshBanner.text}</span>
                  {refreshBanner.showManualLinks && (
                    <span className="inline-flex flex-wrap items-center gap-2 font-medium">
                      <a
                        href={refreshStatus?.manualUrls.ops ?? MANUAL_WORKFLOW_URLS.ops}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1 underline"
                      >
                        대시보드 갱신 수동 실행
                        <ExternalLink className="h-3 w-3" />
                      </a>
                      <a
                        href={refreshStatus?.manualUrls.seed ?? MANUAL_WORKFLOW_URLS.seed}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1 underline"
                      >
                        앱 시드 배포 수동 실행
                        <ExternalLink className="h-3 w-3" />
                      </a>
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    className="font-medium underline cursor-pointer"
                    onClick={() => void handleReloadSnapshotOnly()}
                  >
                    스냅샷 다시 불러오기
                  </button>
                  <button
                    type="button"
                    className="font-medium underline cursor-pointer"
                    onClick={() => setRefreshBanner(null)}
                  >
                    닫기
                  </button>
                </div>
              </div>
            )}

            {uploadNotice && (
              <div
                className={`mb-4 flex items-center justify-between rounded-lg border px-4 py-2.5 text-xs ${
                  uploadNotice.tone === 'error'
                    ? 'border-red-300 bg-red-50 text-red-800'
                    : 'border-blue-200 bg-blue-50 text-blue-900'
                }`}
              >
                <span>{uploadNotice.text}</span>
                <button
                  type="button"
                  className="ml-4 font-medium underline cursor-pointer"
                  onClick={() => setUploadNotice(null)}
                >
                  닫기
                </button>
              </div>
            )}

            {activeTab === 'overview' ? (
              <OverviewView
                snapshot={displayedSnapshot}
                isDemo={isDemo}
                now={now}
                recordsByBusinessId={recordsByBusinessId}
                localCheckedCount={localCheckedCount}
                refreshStatus={refreshStatus}
                refreshPhase={refreshPhase}
                onTriggerRefresh={(scope) => void handleTriggerRefresh(scope)}
                onReloadSnapshot={() => void handleReloadSnapshotOnly()}
                onOpenQueue={handleOpenQueue}
                onTriggerUpload={() => fileInputRef.current?.click()}
                onEnableDemo={() => setIsDemo(true)}
              />
            ) : (
              <ReviewQueueView
                queueSource={queueSource}
                onChangeQueueSource={setQueueSource}
                driftItems={driftReviewItems}
                newCandidates={newCandidates}
                canonicalBacklog={canonicalBacklog}
                checksById={checksById}
                onSaveCheck={handleSaveCheck}
                onClearCheck={handleClearCheck}
                items={reviewItems}
                bucketFilter={bucketFilter}
                onChangeBucketFilter={(next) => {
                  setBucketFilter(next);
                  setSelectedKey(null);
                }}
                recordsByBusinessId={recordsByBusinessId}
                defaultApprover={defaultApprover}
                selectedKey={selectedKey ?? (reviewItems[0] ? itemUniqueKey(reviewItems[0]) : null)}
                onSelectKey={setSelectedKey}
                onSaveRecord={handleSaveRecord}
                onDeleteRecord={handleDeleteRecord}
                onAttachLocationObservation={handleAttachLocationObservation}
                onBackOverview={() => setActiveTab('overview')}
                domainFilter={domainFilter}
                onChangeDomainFilter={setDomainFilter}
                draftStatusFilter={draftStatusFilter}
                onChangeDraftStatusFilter={setDraftStatusFilter}
                searchQuery={searchQuery}
                onChangeSearchQuery={setSearchQuery}
              />
            )}
          </main>
        </div>
      </div>

      <LedgerExportModal
        open={exportModalOpen}
        records={draftedRecords}
        seedVersion={displayedSnapshot.SeedBaseline.seedVersion}
        onClose={() => setExportModalOpen(false)}
        onClearAll={() => setRecordsByBusinessId({})}
      />
    </div>
  );
}

export default App;
