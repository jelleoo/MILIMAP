export type WorkflowKey = 'ops' | 'seed';
export type RefreshScope = 'all' | WorkflowKey;

export interface RefreshEnv {
  GITHUB_DISPATCH_TOKEN?: string;
  GITHUB_REPO?: string;
  GITHUB_REF?: string;
  REQUIRE_CF_ACCESS?: string;
}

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

export interface RefreshConfig {
  token: string | null;
  repo: string;
  ref: string;
  requireCfAccess: boolean;
  manualUrls: ManualWorkflowUrls;
}

interface WorkflowSpec {
  key: WorkflowKey;
  file: string;
  inputs: Record<string, string>;
}

const DEFAULT_REPO = 'jelleoo/MILIMAP';
const DEFAULT_REF = 'dev';
const REPO_PATTERN = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/;
const REF_PATTERN = /^[A-Za-z0-9_./-]+$/;
const GITHUB_API_BASE = 'https://api.github.com';
const GITHUB_API_TIMEOUT_MS = 10_000;

const ACTIVE_RUN_STATUSES = new Set([
  'queued',
  'in_progress',
  'waiting',
  'requested',
  'pending',
]);

export const WORKFLOW_ALLOWLIST: Record<WorkflowKey, WorkflowSpec> = {
  ops: {
    key: 'ops',
    file: 'weekly-benefit-drift-check.yml',
    inputs: { fail_on_fetch_error: 'false' },
  },
  seed: {
    key: 'seed',
    file: 'deploy-public-benefit-seed.yml',
    inputs: { bootstrap: 'false' },
  },
};

const SECURITY_HEADERS: Record<string, string> = {
  'Content-Type': 'application/json; charset=utf-8',
  'Cache-Control': 'no-store',
  'X-Content-Type-Options': 'nosniff',
  'X-Robots-Tag': 'noindex, nofollow',
};

function jsonResponse(body: unknown, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: SECURITY_HEADERS,
  });
}

function buildManualUrls(repo: string): ManualWorkflowUrls {
  return {
    ops: `https://github.com/${repo}/actions/workflows/${WORKFLOW_ALLOWLIST.ops.file}`,
    seed: `https://github.com/${repo}/actions/workflows/${WORKFLOW_ALLOWLIST.seed.file}`,
  };
}

export function resolveRefreshConfig(env: RefreshEnv = {}): RefreshConfig {
  const rawRepo = env.GITHUB_REPO?.trim() ?? '';
  const repo =
    rawRepo && REPO_PATTERN.test(rawRepo) && !rawRepo.includes('..')
      ? rawRepo
      : DEFAULT_REPO;

  const rawRef = env.GITHUB_REF?.trim() ?? '';
  const ref =
    rawRef && REF_PATTERN.test(rawRef) && !rawRef.includes('..') && !rawRef.startsWith('/') && !rawRef.endsWith('/')
      ? rawRef
      : DEFAULT_REF;

  const token = env.GITHUB_DISPATCH_TOKEN?.trim() || null;
  const requireCfAccess = env.REQUIRE_CF_ACCESS?.trim().toLowerCase() !== 'false';

  return {
    token,
    repo,
    ref,
    requireCfAccess,
    manualUrls: buildManualUrls(repo),
  };
}

export function isLocalhostUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    return (
      parsed.hostname === 'localhost' ||
      parsed.hostname === '127.0.0.1' ||
      parsed.hostname === '[::1]' ||
      parsed.hostname === '::1'
    );
  } catch {
    return false;
  }
}

export function validateAccessHeader(request: Request, config: RefreshConfig): Response | null {
  if (!config.requireCfAccess || isLocalhostUrl(request.url)) {
    return null;
  }
  const accessEmail = request.headers.get('Cf-Access-Authenticated-User-Email')?.trim() ?? '';
  if (!accessEmail) {
    return jsonResponse(
      {
        ok: false,
        configured: Boolean(config.token),
        code: 'UNAUTHORIZED',
        message: 'Cloudflare Access 인증 사용자 확인에 실패했습니다. 다시 로그인 후 시도해 주세요.',
        manualUrls: config.manualUrls,
      },
      401,
    );
  }
  return null;
}

export function validatePostOriginAndCsrf(request: Request, config: RefreshConfig): Response | null {
  let expectedOrigin: string;
  try {
    expectedOrigin = new URL(request.url).origin;
  } catch {
    return jsonResponse(
      {
        ok: false,
        configured: Boolean(config.token),
        code: 'FORBIDDEN',
        message: '요청 출처를 확인할 수 없습니다.',
        manualUrls: config.manualUrls,
      },
      403,
    );
  }

  const origin = request.headers.get('Origin')?.trim() ?? '';
  if (!origin || origin !== expectedOrigin) {
    return jsonResponse(
      {
        ok: false,
        configured: Boolean(config.token),
        code: 'FORBIDDEN_ORIGIN',
        message: '동일 출처(Origin)에서 보낸 요청만 허용됩니다.',
        manualUrls: config.manualUrls,
      },
      403,
    );
  }

  const secFetchSite = request.headers.get('Sec-Fetch-Site')?.trim().toLowerCase();
  if (secFetchSite && secFetchSite !== 'same-origin') {
    return jsonResponse(
      {
        ok: false,
        configured: Boolean(config.token),
        code: 'FORBIDDEN_FETCH_SITE',
        message: '교차 사이트 요청은 차단됩니다.',
        manualUrls: config.manualUrls,
      },
      403,
    );
  }

  const csrfAction = request.headers.get('X-Milimap-Ops-Action')?.trim();
  if (csrfAction !== 'refresh') {
    return jsonResponse(
      {
        ok: false,
        configured: Boolean(config.token),
        code: 'MISSING_CSRF_HEADER',
        message: '필수 요청 헤더가 누락되었습니다.',
        manualUrls: config.manualUrls,
      },
      403,
    );
  }

  return null;
}

export function isRunActive(status: string | null | undefined): boolean {
  if (!status) return false;
  return ACTIVE_RUN_STATUSES.has(status.trim().toLowerCase());
}

function sanitizeGitHubHtmlUrl(raw: unknown): string | null {
  if (typeof raw !== 'string') return null;
  const trimmed = raw.trim();
  if (!trimmed.startsWith('https://github.com/')) return null;
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol !== 'https:' || parsed.hostname !== 'github.com') return null;
    return parsed.toString();
  } catch {
    return null;
  }
}

function sanitizeRunSummary(raw: unknown): WorkflowRunSummary | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
  const rec = raw as Record<string, unknown>;
  const id = typeof rec.id === 'number' && Number.isFinite(rec.id) && rec.id > 0 ? rec.id : null;
  const status = typeof rec.status === 'string' && rec.status.trim() ? rec.status.trim() : null;
  if (!id || !status) return null;

  const actorObj =
    rec.actor && typeof rec.actor === 'object' && !Array.isArray(rec.actor)
      ? (rec.actor as Record<string, unknown>)
      : null;
  const triggeringObj =
    rec.triggering_actor && typeof rec.triggering_actor === 'object' && !Array.isArray(rec.triggering_actor)
      ? (rec.triggering_actor as Record<string, unknown>)
      : null;

  const actorLogin =
    typeof actorObj?.login === 'string'
      ? actorObj.login
      : typeof triggeringObj?.login === 'string'
        ? triggeringObj.login
        : null;

  return {
    id,
    status,
    conclusion: typeof rec.conclusion === 'string' ? rec.conclusion : null,
    event: typeof rec.event === 'string' ? rec.event : null,
    createdAt: typeof rec.created_at === 'string' ? rec.created_at : '',
    updatedAt: typeof rec.updated_at === 'string' ? rec.updated_at : '',
    htmlUrl: sanitizeGitHubHtmlUrl(rec.html_url),
    actorLogin,
    isActive: isRunActive(status),
  };
}

class GitHubApiError extends Error {
  readonly upstreamStatus: number;

  constructor(upstreamStatus: number, safeMessage: string) {
    super(safeMessage);
    this.name = 'GitHubApiError';
    this.upstreamStatus = upstreamStatus;
  }
}

function mapGitHubErrorMessage(status: number): string {
  switch (status) {
    case 401:
    case 403:
      return 'GitHub Actions 인증 또는 권한이 거부되었습니다. 토큰 권한(Actions: Read and write)을 확인해 주세요.';
    case 404:
      return 'GitHub 저장소 또는 워크플로 파일을 찾을 수 없습니다.';
    case 422:
      return '워크플로 실행 요청 파라미터가 올바르지 않습니다.';
    case 429:
      return 'GitHub API 요청 한도에 도달했습니다. 잠시 후 다시 시도해 주세요.';
    default:
      return 'GitHub Actions 통신 중 일시적인 오류가 발생했습니다.';
  }
}

async function fetchWithTimeout(
  fetchImpl: typeof fetch,
  url: string,
  init: RequestInit,
  timeoutMs = GITHUB_API_TIMEOUT_MS,
): Promise<Response> {
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetchImpl(url, {
      ...init,
      signal: controller.signal,
    });
  } finally {
    clearTimeout(timeoutId);
  }
}

function buildGitHubHeaders(token: string, includeJsonContentType = false): Record<string, string> {
  const headers: Record<string, string> = {
    Accept: 'application/vnd.github+json',
    Authorization: `Bearer ${token}`,
    'X-GitHub-Api-Version': '2022-11-28',
    'User-Agent': 'milimap-ops-web',
  };
  if (includeJsonContentType) {
    headers['Content-Type'] = 'application/json';
  }
  return headers;
}

export async function fetchLatestWorkflowRun(
  config: RefreshConfig,
  workflowFile: string,
  fetchImpl: typeof fetch = fetch,
): Promise<WorkflowRunSummary | null> {
  if (!config.token) return null;
  const endpoint =
    `${GITHUB_API_BASE}/repos/${config.repo}/actions/workflows/${encodeURIComponent(workflowFile)}/runs` +
    `?branch=${encodeURIComponent(config.ref)}&per_page=5`;

  const response = await fetchWithTimeout(fetchImpl, endpoint, {
    method: 'GET',
    headers: buildGitHubHeaders(config.token),
  });

  if (!response.ok) {
    throw new GitHubApiError(response.status, mapGitHubErrorMessage(response.status));
  }

  const data: unknown = await response.json();
  if (!data || typeof data !== 'object' || Array.isArray(data)) {
    return null;
  }
  const runs = (data as { workflow_runs?: unknown }).workflow_runs;
  if (!Array.isArray(runs) || runs.length === 0) {
    return null;
  }

  for (const run of runs) {
    const parsed = sanitizeRunSummary(run);
    if (parsed) return parsed;
  }
  return null;
}

export async function dispatchWorkflow(
  config: RefreshConfig,
  spec: WorkflowSpec,
  fetchImpl: typeof fetch = fetch,
): Promise<void> {
  if (!config.token) {
    throw new GitHubApiError(503, 'GITHUB_DISPATCH_TOKEN이 설정되지 않았습니다.');
  }
  const endpoint =
    `${GITHUB_API_BASE}/repos/${config.repo}/actions/workflows/${encodeURIComponent(spec.file)}/dispatches`;

  const response = await fetchWithTimeout(fetchImpl, endpoint, {
    method: 'POST',
    headers: buildGitHubHeaders(config.token, true),
    body: JSON.stringify({
      ref: config.ref,
      inputs: spec.inputs,
    }),
  });

  if (!response.ok) {
    throw new GitHubApiError(response.status, mapGitHubErrorMessage(response.status));
  }
}

export async function handleRefreshGet(
  request: Request,
  env: RefreshEnv = {},
  fetchImpl: typeof fetch = fetch,
): Promise<Response> {
  const config = resolveRefreshConfig(env);
  const accessError = validateAccessHeader(request, config);
  if (accessError) return accessError;

  const checkedAtUtc = new Date().toISOString();
  if (!config.token) {
    return jsonResponse(
      {
        ok: true,
        configured: false,
        repo: config.repo,
        ref: config.ref,
        checkedAtUtc,
        inProgress: false,
        workflows: {
          ops: null,
          seed: null,
        },
        manualUrls: config.manualUrls,
      },
      200,
    );
  }

  try {
    const [opsRun, seedRun] = await Promise.all([
      fetchLatestWorkflowRun(config, WORKFLOW_ALLOWLIST.ops.file, fetchImpl),
      fetchLatestWorkflowRun(config, WORKFLOW_ALLOWLIST.seed.file, fetchImpl),
    ]);

    return jsonResponse(
      {
        ok: true,
        configured: true,
        repo: config.repo,
        ref: config.ref,
        checkedAtUtc,
        inProgress: Boolean(opsRun?.isActive || seedRun?.isActive),
        workflows: {
          ops: opsRun,
          seed: seedRun,
        },
        manualUrls: config.manualUrls,
      },
      200,
    );
  } catch (error) {
    const message =
      error instanceof GitHubApiError
        ? error.message
        : 'GitHub Actions 상태를 조회하지 못했습니다.';
    return jsonResponse(
      {
        ok: false,
        configured: true,
        code: 'UPSTREAM_ERROR',
        message,
        repo: config.repo,
        ref: config.ref,
        checkedAtUtc,
        inProgress: false,
        workflows: {
          ops: null,
          seed: null,
        },
        manualUrls: config.manualUrls,
      },
      502,
    );
  }
}

async function parsePostScope(request: Request): Promise<{ ok: true; scope: RefreshScope } | { ok: false; message: string }> {
  const rawBody = await request.text();
  if (!rawBody.trim()) {
    return { ok: true, scope: 'all' };
  }

  let parsed: unknown;
  try {
    parsed = JSON.parse(rawBody);
  } catch {
    return { ok: false, message: '요청 본문 JSON 형식이 올바르지 않습니다.' };
  }

  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    return { ok: false, message: '요청 본문은 객체여야 합니다.' };
  }

  const scope = (parsed as { scope?: unknown }).scope;
  if (scope === undefined) {
    return { ok: true, scope: 'all' };
  }
  if (scope === 'all' || scope === 'ops' || scope === 'seed') {
    return { ok: true, scope };
  }
  return { ok: false, message: '허용되지 않은 갱신 범위(scope)입니다.' };
}

export async function handleRefreshPost(
  request: Request,
  env: RefreshEnv = {},
  fetchImpl: typeof fetch = fetch,
): Promise<Response> {
  const config = resolveRefreshConfig(env);
  const accessError = validateAccessHeader(request, config);
  if (accessError) return accessError;

  const csrfError = validatePostOriginAndCsrf(request, config);
  if (csrfError) return csrfError;

  if (!config.token) {
    return jsonResponse(
      {
        ok: false,
        configured: false,
        code: 'NOT_CONFIGURED',
        message:
          'Cloudflare Pages 환경 시크릿(GITHUB_DISPATCH_TOKEN)이 아직 등록되지 않아 자동 실행을 사용할 수 없습니다. GitHub Actions 링크에서 수동 실행하거나 토큰을 등록해 주세요.',
        manualUrls: config.manualUrls,
      },
      503,
    );
  }

  const parsedScope = await parsePostScope(request);
  if (!parsedScope.ok) {
    return jsonResponse(
      {
        ok: false,
        configured: true,
        code: 'INVALID_REQUEST',
        message: parsedScope.message,
        manualUrls: config.manualUrls,
      },
      400,
    );
  }

  const scope = parsedScope.scope;
  const targets: WorkflowKey[] = scope === 'all' ? ['ops', 'seed'] : [scope];
  const checkedAtUtc = new Date().toISOString();

  let currentOpsRun: WorkflowRunSummary | null = null;
  let currentSeedRun: WorkflowRunSummary | null = null;
  try {
    [currentOpsRun, currentSeedRun] = await Promise.all([
      fetchLatestWorkflowRun(config, WORKFLOW_ALLOWLIST.ops.file, fetchImpl),
      fetchLatestWorkflowRun(config, WORKFLOW_ALLOWLIST.seed.file, fetchImpl),
    ]);
  } catch (error) {
    const message =
      error instanceof GitHubApiError
        ? error.message
        : '현재 워크플로 실행 상태를 확인하지 못했습니다.';
    return jsonResponse(
      {
        ok: false,
        configured: true,
        code: 'UPSTREAM_ERROR',
        message,
        manualUrls: config.manualUrls,
      },
      502,
    );
  }

  const currentRuns: Record<WorkflowKey, WorkflowRunSummary | null> = {
    ops: currentOpsRun,
    seed: currentSeedRun,
  };

  const triggered: WorkflowKey[] = [];
  const alreadyRunning: WorkflowKey[] = [];
  const failed: Array<{ workflow: WorkflowKey; message: string }> = [];

  for (const key of targets) {
    if (currentRuns[key]?.isActive) {
      alreadyRunning.push(key);
      continue;
    }

    try {
      await dispatchWorkflow(config, WORKFLOW_ALLOWLIST[key], fetchImpl);
      triggered.push(key);
    } catch (error) {
      failed.push({
        workflow: key,
        message:
          error instanceof GitHubApiError
            ? error.message
            : '워크플로 실행 요청에 실패했습니다.',
      });
    }
  }

  if (triggered.length === 0 && alreadyRunning.length === 0 && failed.length > 0) {
    return jsonResponse(
      {
        ok: false,
        configured: true,
        code: 'DISPATCH_FAILED',
        scope,
        message: failed[0].message,
        triggered,
        alreadyRunning,
        failed,
        workflows: currentRuns,
        checkedAtUtc,
        manualUrls: config.manualUrls,
      },
      502,
    );
  }

  return jsonResponse(
    {
      ok: true,
      configured: true,
      scope,
      triggered,
      alreadyRunning,
      failed,
      workflows: currentRuns,
      checkedAtUtc,
      manualUrls: config.manualUrls,
    },
    202,
  );
}
