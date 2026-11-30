import { describe, expect, it } from 'vitest';
import {
  handleRefreshGet,
  handleRefreshPost,
  isLocalhostUrl,
  isRunActive,
  resolveRefreshConfig,
} from '../githubRefreshCore';

function makeJsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('githubRefreshCore', () => {
  it('validates localhost hostnames strictly', () => {
    expect(isLocalhostUrl('http://localhost:8788/api/refresh')).toBe(true);
    expect(isLocalhostUrl('http://127.0.0.1:8788/api/refresh')).toBe(true);
    expect(isLocalhostUrl('http://[::1]:8788/api/refresh')).toBe(true);
    expect(isLocalhostUrl('https://milimap-ops-web.pages.dev/api/refresh')).toBe(false);
    expect(isLocalhostUrl('https://localhost.evil.com/api/refresh')).toBe(false);
  });

  it('sanitizes repo and ref overrides safely', () => {
    const valid = resolveRefreshConfig({
      GITHUB_DISPATCH_TOKEN: 'secret-token',
      GITHUB_REPO: 'jelleoo/MILIMAP',
      GITHUB_REF: 'dev',
    });
    expect(valid.repo).toBe('jelleoo/MILIMAP');
    expect(valid.ref).toBe('dev');

    const invalid = resolveRefreshConfig({
      GITHUB_REPO: 'invalid repo/../bad',
      GITHUB_REF: '../main',
    });
    expect(invalid.repo).toBe('jelleoo/MILIMAP');
    expect(invalid.ref).toBe('dev');
  });

  it('returns unconfigured 200 on GET and 503 on POST when GITHUB_DISPATCH_TOKEN is missing', async () => {
    const getReq = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'GET',
      headers: { 'Cf-Access-Authenticated-User-Email': 'dev@milimap.test' },
    });
    const getResp = await handleRefreshGet(getReq, {});
    expect(getResp.status).toBe(200);
    expect(getResp.headers.get('Cache-Control')).toBe('no-store');
    const getBody = (await getResp.json()) as { configured: boolean; manualUrls: { ops: string; seed: string } };
    expect(getBody.configured).toBe(false);
    expect(getBody.manualUrls.ops).toContain('weekly-benefit-drift-check.yml');
    expect(getBody.manualUrls.seed).toContain('deploy-public-benefit-seed.yml');

    const postReq = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'https://milimap-ops-web.pages.dev',
        'Sec-Fetch-Site': 'same-origin',
        'X-Milimap-Ops-Action': 'refresh',
        'Cf-Access-Authenticated-User-Email': 'dev@milimap.test',
      },
      body: JSON.stringify({ scope: 'all' }),
    });
    const postResp = await handleRefreshPost(postReq, {});
    expect(postResp.status).toBe(503);
    const postBody = (await postResp.json()) as { ok: boolean; code: string };
    expect(postBody.ok).toBe(false);
    expect(postBody.code).toBe('NOT_CONFIGURED');
  });

  it('rejects requests without Cloudflare Access email on production host but allows localhost', async () => {
    const prodNoAccess = new Request('https://milimap-ops-web.pages.dev/api/refresh', { method: 'GET' });
    const prodResp = await handleRefreshGet(prodNoAccess, {});
    expect(prodResp.status).toBe(401);

    const localReq = new Request('http://localhost:8788/api/refresh', { method: 'GET' });
    const localResp = await handleRefreshGet(localReq, {});
    expect(localResp.status).toBe(200);
  });

  it('rejects POST requests with mismatched Origin, cross-site Sec-Fetch-Site, or missing CSRF header', async () => {
    const env = { GITHUB_DISPATCH_TOKEN: 'ghp_test_token' };

    const badOrigin = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'https://evil.example',
        'Sec-Fetch-Site': 'same-origin',
        'X-Milimap-Ops-Action': 'refresh',
        'Cf-Access-Authenticated-User-Email': 'dev@milimap.test',
      },
    });
    expect((await handleRefreshPost(badOrigin, env)).status).toBe(403);

    const crossSite = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'https://milimap-ops-web.pages.dev',
        'Sec-Fetch-Site': 'cross-site',
        'X-Milimap-Ops-Action': 'refresh',
        'Cf-Access-Authenticated-User-Email': 'dev@milimap.test',
      },
    });
    expect((await handleRefreshPost(crossSite, env)).status).toBe(403);

    const missingCsrf = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'https://milimap-ops-web.pages.dev',
        'Sec-Fetch-Site': 'same-origin',
        'Cf-Access-Authenticated-User-Email': 'dev@milimap.test',
      },
    });
    expect((await handleRefreshPost(missingCsrf, env)).status).toBe(403);
  });

  it('aggregates latest ops and seed runs on GET and sanitizes htmlUrl', async () => {
    const mockFetch: typeof fetch = async (input) => {
      const url = String(input);
      if (url.includes('weekly-benefit-drift-check.yml/runs')) {
        return makeJsonResponse({
          workflow_runs: [
            {
              id: 101,
              status: 'in_progress',
              conclusion: null,
              event: 'workflow_dispatch',
              created_at: '2026-11-30T06:00:00Z',
              updated_at: '2026-11-30T06:00:30Z',
              html_url: 'https://github.com/jelleoo/MILIMAP/actions/runs/101',
              actor: { login: 'ilwoo-maker' },
            },
          ],
        });
      }
      if (url.includes('deploy-public-benefit-seed.yml/runs')) {
        return makeJsonResponse({
          workflow_runs: [
            {
              id: 202,
              status: 'completed',
              conclusion: 'success',
              event: 'push',
              created_at: '2026-11-30T05:00:00Z',
              updated_at: '2026-11-30T05:01:00Z',
              html_url: 'https://evil.example/phish',
              actor: { login: 'jelleoo' },
            },
          ],
        });
      }
      return makeJsonResponse({}, 404);
    };

    const req = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'GET',
      headers: { 'Cf-Access-Authenticated-User-Email': 'dev@milimap.test' },
    });
    const resp = await handleRefreshGet(req, { GITHUB_DISPATCH_TOKEN: 'ghp_test_token' }, mockFetch);
    expect(resp.status).toBe(200);
    const body = (await resp.json()) as {
      configured: boolean;
      inProgress: boolean;
      workflows: {
        ops: { id: number; htmlUrl: string | null; isActive: boolean } | null;
        seed: { id: number; htmlUrl: string | null; isActive: boolean } | null;
      };
    };
    expect(body.configured).toBe(true);
    expect(body.inProgress).toBe(true);
    expect(body.workflows.ops?.id).toBe(101);
    expect(body.workflows.ops?.htmlUrl).toBe('https://github.com/jelleoo/MILIMAP/actions/runs/101');
    expect(body.workflows.ops?.isActive).toBe(true);
    expect(body.workflows.seed?.id).toBe(202);
    expect(body.workflows.seed?.htmlUrl).toBeNull();
    expect(body.workflows.seed?.isActive).toBe(false);
  });

  it('dispatches Option B workflows and skips any already-active workflow without duplicate dispatch', async () => {
    const dispatchedUrls: string[] = [];
    const mockFetch: typeof fetch = async (input, init) => {
      const url = String(input);
      if (init?.method === 'GET' && url.includes('weekly-benefit-drift-check.yml/runs')) {
        return makeJsonResponse({
          workflow_runs: [
            {
              id: 301,
              status: 'completed',
              conclusion: 'success',
              created_at: '2026-11-30T04:00:00Z',
              updated_at: '2026-11-30T04:01:00Z',
              html_url: 'https://github.com/jelleoo/MILIMAP/actions/runs/301',
            },
          ],
        });
      }
      if (init?.method === 'GET' && url.includes('deploy-public-benefit-seed.yml/runs')) {
        return makeJsonResponse({
          workflow_runs: [
            {
              id: 302,
              status: 'queued',
              conclusion: null,
              created_at: '2026-11-30T06:10:00Z',
              updated_at: '2026-11-30T06:10:01Z',
              html_url: 'https://github.com/jelleoo/MILIMAP/actions/runs/302',
            },
          ],
        });
      }
      if (init?.method === 'POST' && url.endsWith('/dispatches')) {
        dispatchedUrls.push(url);
        return new Response(null, { status: 204 });
      }
      return makeJsonResponse({}, 404);
    };

    const req = new Request('https://milimap-ops-web.pages.dev/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'https://milimap-ops-web.pages.dev',
        'Sec-Fetch-Site': 'same-origin',
        'X-Milimap-Ops-Action': 'refresh',
        'Cf-Access-Authenticated-User-Email': 'dev@milimap.test',
      },
      body: JSON.stringify({ scope: 'all' }),
    });
    const resp = await handleRefreshPost(req, { GITHUB_DISPATCH_TOKEN: 'ghp_test_token' }, mockFetch);
    expect(resp.status).toBe(202);
    const body = (await resp.json()) as {
      ok: boolean;
      triggered: string[];
      alreadyRunning: string[];
      failed: unknown[];
    };
    expect(body.ok).toBe(true);
    expect(body.triggered).toEqual(['ops']);
    expect(body.alreadyRunning).toEqual(['seed']);
    expect(body.failed).toEqual([]);
    expect(dispatchedUrls).toHaveLength(1);
    expect(dispatchedUrls[0]).toContain('weekly-benefit-drift-check.yml/dispatches');
  });

  it('rejects invalid POST scope and masks upstream secret/error details', async () => {
    const env = { GITHUB_DISPATCH_TOKEN: 'super_secret_pat_value' };
    const invalidScopeReq = new Request('http://localhost:8788/api/refresh', {
      method: 'POST',
      headers: {
        Origin: 'http://localhost:8788',
        'Sec-Fetch-Site': 'same-origin',
        'X-Milimap-Ops-Action': 'refresh',
      },
      body: JSON.stringify({ scope: 'arbitrary-workflow' }),
    });
    expect((await handleRefreshPost(invalidScopeReq, env)).status).toBe(400);

    const upstreamFailFetch: typeof fetch = async () =>
      new Response('raw upstream leak super_secret_pat_value', { status: 403 });
    const getReq = new Request('http://localhost:8788/api/refresh', { method: 'GET' });
    const getResp = await handleRefreshGet(getReq, env, upstreamFailFetch);
    expect(getResp.status).toBe(502);
    const text = await getResp.text();
    expect(text).not.toContain('super_secret_pat_value');
    expect(text).not.toContain('raw upstream leak');
  });

  it('recognizes all active GitHub run statuses', () => {
    expect(isRunActive('queued')).toBe(true);
    expect(isRunActive('in_progress')).toBe(true);
    expect(isRunActive('waiting')).toBe(true);
    expect(isRunActive('completed')).toBe(false);
    expect(isRunActive(null)).toBe(false);
  });
});
