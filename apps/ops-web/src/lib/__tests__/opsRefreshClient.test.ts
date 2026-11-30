import { describe, expect, it } from 'vitest';
import {
  fetchRefreshStatus,
  formatWorkflowStatusLabel,
  hasActiveWorkflow,
  MANUAL_WORKFLOW_URLS,
  triggerOpsRefresh,
} from '../opsRefreshClient';

describe('opsRefreshClient', () => {
  it('treats non-JSON HTML responses (e.g., local Vite SPA fallback) as unavailable cleanly', async () => {
    const htmlFetch: typeof fetch = async () =>
      new Response('<!doctype html><html></html>', {
        status: 200,
        headers: { 'Content-Type': 'text/html; charset=utf-8' },
      });

    const status = await fetchRefreshStatus(htmlFetch);
    expect(status.available).toBe(false);
    expect(status.configured).toBe(false);
    expect(status.manualUrls).toEqual(MANUAL_WORKFLOW_URLS);

    const trigger = await triggerOpsRefresh('all', htmlFetch);
    expect(trigger.available).toBe(false);
    expect(trigger.ok).toBe(false);
    expect(trigger.code).toBe('UNAVAILABLE');
  });

  it('sends required CSRF header and parses Option B dispatch JSON response', async () => {
    let capturedMethod = '';
    let capturedCsrf = '';
    let capturedBody = '';

    const apiFetch: typeof fetch = async (_input, init) => {
      capturedMethod = init?.method ?? '';
      const headers = new Headers(init?.headers);
      capturedCsrf = headers.get('X-Milimap-Ops-Action') ?? '';
      capturedBody = typeof init?.body === 'string' ? init.body : '';
      return new Response(
        JSON.stringify({
          ok: true,
          configured: true,
          scope: 'all',
          triggered: ['ops', 'seed'],
          alreadyRunning: [],
          failed: [],
          workflows: {
            ops: {
              id: 10,
              status: 'completed',
              conclusion: 'success',
              event: 'schedule',
              createdAt: '2026-11-30T00:00:00Z',
              updatedAt: '2026-11-30T00:01:00Z',
              htmlUrl: 'https://github.com/jelleoo/MILIMAP/actions/runs/10',
              actorLogin: 'github-actions',
              isActive: false,
            },
            seed: null,
          },
          manualUrls: MANUAL_WORKFLOW_URLS,
        }),
        {
          status: 202,
          headers: { 'Content-Type': 'application/json' },
        },
      );
    };

    const res = await triggerOpsRefresh('all', apiFetch);
    expect(capturedMethod).toBe('POST');
    expect(capturedCsrf).toBe('refresh');
    expect(JSON.parse(capturedBody)).toEqual({ scope: 'all' });
    expect(res.available).toBe(true);
    expect(res.ok).toBe(true);
    expect(res.triggered).toEqual(['ops', 'seed']);
    expect(res.workflows.ops?.htmlUrl).toBe('https://github.com/jelleoo/MILIMAP/actions/runs/10');
  });

  it('formats workflow status labels and detects active workflows', () => {
    expect(formatWorkflowStatusLabel(null).label).toBe('기록 없음');
    expect(
      formatWorkflowStatusLabel({
        id: 1,
        status: 'in_progress',
        conclusion: null,
        event: 'workflow_dispatch',
        createdAt: '',
        updatedAt: '',
        htmlUrl: null,
        actorLogin: null,
        isActive: true,
      }),
    ).toEqual({ label: '실행 중', tone: 'blue' });

    expect(
      formatWorkflowStatusLabel({
        id: 2,
        status: 'completed',
        conclusion: 'success',
        event: 'schedule',
        createdAt: '',
        updatedAt: '',
        htmlUrl: null,
        actorLogin: null,
        isActive: false,
      }),
    ).toEqual({ label: '완료 (정상)', tone: 'emerald' });

    expect(
      hasActiveWorkflow({
        inProgress: false,
        workflows: {
          ops: null,
          seed: {
            id: 3,
            status: 'queued',
            conclusion: null,
            event: 'workflow_dispatch',
            createdAt: '',
            updatedAt: '',
            htmlUrl: null,
            actorLogin: null,
            isActive: true,
          },
        },
      }),
    ).toBe(true);
  });
});
