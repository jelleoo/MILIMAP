import { sanitizeHttpUrl } from './safeUrl';

export type WorkflowKey = 'ops' | 'seed';
export type RefreshScope = 'all' | WorkflowKey;
export type RefreshPhase = 'idle' | 'triggering' | 'running' | 'reloading';

export interface WorkflowRunSummary {
  id: number;
  status: string;
  conclusion: string | null;
  event: string | null;
  createdAt: string;
  updatedAt: string;
  htmlUrl: string | null;
  actorLogin: string | null;
  isActive: boolean;
}

export interface ManualWorkflowUrls {
  ops: string;
  seed: string;
}

export interface RefreshStatusResponse {
  available: boolean;
  ok: boolean;
  configured: boolean;
  repo?: string;
  ref?: string;
  checkedAtUtc: string;
  inProgress: boolean;
  workflows: Record<WorkflowKey, WorkflowRunSummary | null>;
  manualUrls: ManualWorkflowUrls;
  code?: string;
  message?: string;
}

export interface TriggerRefreshResponse {
  available: boolean;
  ok: boolean;
  configured: boolean;
  code?: string;
  message?: string;
  scope?: RefreshScope;
  triggered: WorkflowKey[];
  alreadyRunning: WorkflowKey[];
  failed: Array<{ workflow: WorkflowKey; message: string }>;
  workflows: Record<WorkflowKey, WorkflowRunSummary | null>;
  checkedAtUtc?: string;
  manualUrls: ManualWorkflowUrls;
}

export const MANUAL_WORKFLOW_URLS: ManualWorkflowUrls = {
  ops: 'https://github.com/jelleoo/MILIMAP/actions/workflows/weekly-benefit-drift-check.yml',
  seed: 'https://github.com/jelleoo/MILIMAP/actions/workflows/deploy-public-benefit-seed.yml',
};

function sanitizeManualUrls(raw: unknown): ManualWorkflowUrls {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return MANUAL_WORKFLOW_URLS;
  }
  const obj = raw as { ops?: unknown; seed?: unknown };
  const ops = typeof obj.ops === 'string' ? sanitizeHttpUrl(obj.ops) : null;
  const seed = typeof obj.seed === 'string' ? sanitizeHttpUrl(obj.seed) : null;
  return {
    ops: ops ?? MANUAL_WORKFLOW_URLS.ops,
    seed: seed ?? MANUAL_WORKFLOW_URLS.seed,
  };
}

function sanitizeWorkflowRun(raw: unknown): WorkflowRunSummary | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
  const rec = raw as Record<string, unknown>;
  if (typeof rec.id !== 'number' || !Number.isFinite(rec.id) || typeof rec.status !== 'string') {
    return null;
  }
  return {
    id: rec.id,
    status: rec.status,
    conclusion: typeof rec.conclusion === 'string' ? rec.conclusion : null,
    event: typeof rec.event === 'string' ? rec.event : null,
    createdAt: typeof rec.createdAt === 'string' ? rec.createdAt : '',
    updatedAt: typeof rec.updatedAt === 'string' ? rec.updatedAt : '',
    htmlUrl: typeof rec.htmlUrl === 'string' ? sanitizeHttpUrl(rec.htmlUrl) : null,
    actorLogin: typeof rec.actorLogin === 'string' ? rec.actorLogin : null,
    isActive: Boolean(rec.isActive),
  };
}

function sanitizeWorkflowMap(raw: unknown): Record<WorkflowKey, WorkflowRunSummary | null> {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return { ops: null, seed: null };
  }
  const obj = raw as { ops?: unknown; seed?: unknown };
  return {
    ops: sanitizeWorkflowRun(obj.ops),
    seed: sanitizeWorkflowRun(obj.seed),
  };
}

function isJsonResponse(response: Response): boolean {
  const contentType = response.headers.get('content-type') ?? '';
  return contentType.toLowerCase().includes('application/json');
}

export function hasActiveWorkflow(status: Pick<RefreshStatusResponse, 'inProgress' | 'workflows'> | null): boolean {
  if (!status) return false;
  return Boolean(status.inProgress || status.workflows.ops?.isActive || status.workflows.seed?.isActive);
}

export function formatWorkflowStatusLabel(
  run: WorkflowRunSummary | null,
): { label: string; tone: 'neutral' | 'blue' | 'emerald' | 'amber' | 'red' } {
  if (!run) {
    return { label: '기록 없음', tone: 'neutral' };
  }
  if (run.isActive) {
    const normalized = run.status.trim().toLowerCase();
    return {
      label: normalized === 'queued' || normalized === 'waiting' ? '대기 중' : '실행 중',
      tone: 'blue',
    };
  }
  switch (run.conclusion) {
    case 'success':
      return { label: '완료 (정상)', tone: 'emerald' };
    case 'failure':
    case 'timed_out':
      return { label: '일부 실패 · 확인 필요', tone: 'red' };
    case 'cancelled':
      return { label: '취소됨', tone: 'amber' };
    case 'skipped':
      return { label: '건너뜀', tone: 'neutral' };
    default:
      return { label: run.conclusion || run.status, tone: 'neutral' };
  }
}

export async function fetchRefreshStatus(
  fetchImpl: typeof fetch = fetch,
): Promise<RefreshStatusResponse> {
  const response = await fetchImpl('/api/refresh', {
    method: 'GET',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  });

  if (!isJsonResponse(response)) {
    return {
      available: false,
      ok: false,
      configured: false,
      inProgress: false,
      checkedAtUtc: '',
      workflows: { ops: null, seed: null },
      manualUrls: MANUAL_WORKFLOW_URLS,
    };
  }

  const parsed = (await response.json()) as Record<string, unknown>;
  const workflows = sanitizeWorkflowMap(parsed.workflows);
  return {
    available: true,
    ok: Boolean(parsed.ok),
    configured: Boolean(parsed.configured),
    repo: typeof parsed.repo === 'string' ? parsed.repo : undefined,
    ref: typeof parsed.ref === 'string' ? parsed.ref : undefined,
    checkedAtUtc: typeof parsed.checkedAtUtc === 'string' ? parsed.checkedAtUtc : '',
    inProgress: Boolean(parsed.inProgress || workflows.ops?.isActive || workflows.seed?.isActive),
    workflows,
    manualUrls: sanitizeManualUrls(parsed.manualUrls),
    code: typeof parsed.code === 'string' ? parsed.code : undefined,
    message: typeof parsed.message === 'string' ? parsed.message : undefined,
  };
}

export async function triggerOpsRefresh(
  scope: RefreshScope = 'all',
  fetchImpl: typeof fetch = fetch,
): Promise<TriggerRefreshResponse> {
  const response = await fetchImpl('/api/refresh', {
    method: 'POST',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      'X-Milimap-Ops-Action': 'refresh',
    },
    body: JSON.stringify({ scope }),
  });

  if (!isJsonResponse(response)) {
    return {
      available: false,
      ok: false,
      configured: false,
      code: 'UNAVAILABLE',
      message:
        '현재 환경에서는 원클릭 갱신 API(/api/refresh)를 사용할 수 없습니다. Cloudflare Pages 배포 사이트에서 실행하거나 GitHub Actions 링크로 수동 실행해 주세요.',
      triggered: [],
      alreadyRunning: [],
      failed: [],
      workflows: { ops: null, seed: null },
      manualUrls: MANUAL_WORKFLOW_URLS,
    };
  }

  const parsed = (await response.json()) as Record<string, unknown>;
  const toKeyArray = (val: unknown): WorkflowKey[] =>
    Array.isArray(val) ? val.filter((item): item is WorkflowKey => item === 'ops' || item === 'seed') : [];
  const failed = Array.isArray(parsed.failed)
    ? parsed.failed
        .filter(
          (item): item is { workflow: WorkflowKey; message: string } =>
            Boolean(item) &&
            typeof item === 'object' &&
            ((item as { workflow?: unknown }).workflow === 'ops' ||
              (item as { workflow?: unknown }).workflow === 'seed') &&
            typeof (item as { message?: unknown }).message === 'string',
        )
    : [];

  return {
    available: true,
    ok: Boolean(parsed.ok),
    configured: Boolean(parsed.configured),
    code: typeof parsed.code === 'string' ? parsed.code : undefined,
    message: typeof parsed.message === 'string' ? parsed.message : undefined,
    scope:
      parsed.scope === 'all' || parsed.scope === 'ops' || parsed.scope === 'seed'
        ? parsed.scope
        : scope,
    triggered: toKeyArray(parsed.triggered),
    alreadyRunning: toKeyArray(parsed.alreadyRunning),
    failed,
    workflows: sanitizeWorkflowMap(parsed.workflows),
    checkedAtUtc: typeof parsed.checkedAtUtc === 'string' ? parsed.checkedAtUtc : undefined,
    manualUrls: sanitizeManualUrls(parsed.manualUrls),
  };
}
