import { describe, expect, it } from 'vitest';
import {
  formatKstDate,
  formatKstDateTime,
  getKstRefreshMeta,
  getPrimaryRefreshTimestamp,
  parseIsoTimestamp,
} from '../dateFormat';

describe('dateFormat', () => {
  it('converts UTC ISO timestamps into full and compact KST strings', () => {
    const mondayScheduledUtc = '2026-11-29T19:02:15Z';
    expect(formatKstDateTime(mondayScheduledUtc)).toBe('2026년 11월 30일 (월) 04:02 KST');
    expect(formatKstDateTime(mondayScheduledUtc, { compact: true })).toBe('2026.11.30 04:02 KST');
    expect(formatKstDate(mondayScheduledUtc)).toBe('2026-11-30');
  });

  it('handles year and month rollover across UTC midnight into KST', () => {
    expect(formatKstDateTime('2026-12-31T15:30:00Z')).toBe('2027년 1월 1일 (금) 00:30 KST');
    expect(formatKstDateTime('2026-12-31T15:30:00Z', { compact: true })).toBe(
      '2027.01.01 00:30 KST',
    );
    expect(formatKstDate('2026-12-31T15:30:00Z')).toBe('2027-01-01');
  });

  it('returns fallback text for missing or malformed timestamps', () => {
    expect(parseIsoTimestamp('')).toBeNull();
    expect(parseIsoTimestamp('   ')).toBeNull();
    expect(parseIsoTimestamp('not-a-date')).toBeNull();
    expect(formatKstDateTime(undefined)).toBe('기록 없음');
    expect(formatKstDateTime('')).toBe('기록 없음');
    expect(formatKstDateTime('invalid')).toBe('기록 없음');
    expect(formatKstDate('')).toBe('-');
  });

  it('computes KST calendar-day freshness badges and relative elapsed text', () => {
    const sameKstMinutes = getKstRefreshMeta(
      '2026-11-30T04:00:00.000Z',
      new Date('2026-11-30T04:12:00Z'),
    );
    expect(sameKstMinutes.isTodayKst).toBe(true);
    expect(sameKstMinutes.badgeLabel).toBe('오늘 갱신됨');
    expect(sameKstMinutes.badgeTone).toBe('emerald');
    expect(sameKstMinutes.relativeText).toBe('12분 전');
    expect(sameKstMinutes.utcIso).toBe('2026-11-30T04:00:00Z');

    const sameKstDay = getKstRefreshMeta('2026-11-29T19:02:00Z', new Date('2026-11-30T04:53:00Z'));
    expect(sameKstDay.valid).toBe(true);
    expect(sameKstDay.isTodayKst).toBe(true);
    expect(sameKstDay.badgeLabel).toBe('오늘 갱신됨');
    expect(sameKstDay.badgeTone).toBe('emerald');
    expect(sameKstDay.relativeText).toBe('9시간 전');

    // Same UTC date (2026-11-29), but 14:50Z is 23:50 KST Nov 29 and 15:10Z is 00:10 KST Nov 30.
    const acrossKstMidnight = getKstRefreshMeta(
      '2026-11-29T14:50:00Z',
      new Date('2026-11-29T15:10:00Z'),
    );
    expect(acrossKstMidnight.isTodayKst).toBe(false);
    expect(acrossKstMidnight.badgeLabel).toBe('어제 갱신됨');
    expect(acrossKstMidnight.badgeTone).toBe('blue');
    expect(acrossKstMidnight.relativeText).toBe('20분 전');

    const yesterdayOver24h = getKstRefreshMeta(
      '2026-11-29T00:00:00Z',
      new Date('2026-11-30T05:00:00Z'),
    );
    expect(yesterdayOver24h.badgeLabel).toBe('어제 갱신됨');
    expect(yesterdayOver24h.badgeTone).toBe('blue');
    expect(yesterdayOver24h.relativeText).toBe('1일 전');

    const sevenDaysAgo = getKstRefreshMeta(
      '2026-11-23T04:00:00Z',
      new Date('2026-11-30T04:00:00Z'),
    );
    expect(sevenDaysAgo.isTodayKst).toBe(false);
    expect(sevenDaysAgo.badgeLabel).toBe('7일 전 갱신');
    expect(sevenDaysAgo.badgeTone).toBe('neutral');
    expect(sevenDaysAgo.relativeText).toBe('7일 전');

    const eightDaysAgo = getKstRefreshMeta(
      '2026-11-22T04:00:00Z',
      new Date('2026-11-30T04:00:00Z'),
    );
    expect(eightDaysAgo.isTodayKst).toBe(false);
    expect(eightDaysAgo.badgeLabel).toBe('8일 전 갱신');
    expect(eightDaysAgo.badgeTone).toBe('amber');

    const missing = getKstRefreshMeta('');
    expect(missing.valid).toBe(false);
    expect(missing.formattedFull).toBe('기록 없음');
    expect(missing.badgeLabel).toBe('갱신 기록 없음');
    expect(missing.badgeTone).toBe('neutral');

    const slightClockSkew = getKstRefreshMeta(
      '2026-11-30T04:00:05Z',
      new Date('2026-11-30T04:00:00Z'),
    );
    expect(slightClockSkew.valid).toBe(true);
    expect(slightClockSkew.isTodayKst).toBe(true);
    expect(slightClockSkew.badgeLabel).toBe('오늘 갱신됨');
    expect(slightClockSkew.relativeText).toBe('방금 전');

    const futureBeyondTolerance = getKstRefreshMeta(
      '2026-12-01T04:00:00Z',
      new Date('2026-11-30T04:00:00Z'),
    );
    expect(futureBeyondTolerance.valid).toBe(true);
    expect(futureBeyondTolerance.isTodayKst).toBe(false);
    expect(futureBeyondTolerance.badgeLabel).toBe('미래 시각 기록');
    expect(futureBeyondTolerance.badgeTone).toBe('neutral');
    expect(futureBeyondTolerance.relativeText).toBe('');
  });

  it('selects the most recent valid timestamp across snapshot, WeeklyDrift, and ReviewQueue', () => {
    expect(
      getPrimaryRefreshTimestamp({
        GeneratedAtUtc: '2026-11-30T04:00:00Z',
        WeeklyDrift: {
          contractType: 'WeeklyBenefitDriftSummary',
          contractVersion: 1,
          generatedAtUtc: '2026-11-30T03:55:00Z',
          canonicalRowCount: 0,
          automaticCanonicalMutation: false,
          sources: [],
        },
        ReviewQueue: null,
      }),
    ).toBe('2026-11-30T04:00:00Z');

    // Uploaded standalone WeeklyDrift newer than baseline GeneratedAtUtc
    expect(
      getPrimaryRefreshTimestamp({
        GeneratedAtUtc: '2026-11-26T10:28:52Z',
        WeeklyDrift: {
          contractType: 'WeeklyBenefitDriftSummary',
          contractVersion: 1,
          generatedAtUtc: '2026-11-30T03:55:00Z',
          canonicalRowCount: 0,
          automaticCanonicalMutation: false,
          sources: [],
        },
        ReviewQueue: null,
      }),
    ).toBe('2026-11-30T03:55:00Z');

    // Uploaded standalone ReviewQueue newer than both
    expect(
      getPrimaryRefreshTimestamp({
        GeneratedAtUtc: '2026-11-26T10:28:52Z',
        WeeklyDrift: null,
        ReviewQueue: {
          ContractType: 'Phase5ReviewQueueExport',
          ContractVersion: 1,
          ExportedAt: '2026-11-30T05:10:00Z',
          Summary: {
            ExportedItemCount: 0,
            FastReviewCount: 0,
            DomainReviewCount: 0,
            DiagnosticHoldCount: 0,
            BenefitItemCount: 0,
            LocationItemCount: 0,
            ApprovalRequired: false,
            ProductionAction: 'NONE',
          },
          Items: [],
        },
      }),
    ).toBe('2026-11-30T05:10:00Z');

    expect(
      getPrimaryRefreshTimestamp({
        GeneratedAtUtc: '',
        WeeklyDrift: null,
        ReviewQueue: null,
      }),
    ).toBeNull();
  });
});
