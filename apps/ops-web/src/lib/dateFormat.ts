import type { OpsDashboardSnapshot } from '../types/ops';

const KST_OFFSET_MS = 9 * 60 * 60 * 1000;
const MS_PER_MINUTE = 60_000;
const MS_PER_HOUR = 3_600_000;
const MS_PER_DAY = 86_400_000;
const CLOCK_SKEW_TOLERANCE_MS = 5 * MS_PER_MINUTE;
const KST_WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'] as const;

export interface KstRefreshMeta {
  valid: boolean;
  formattedFull: string;
  formattedCompact: string;
  isTodayKst: boolean;
  badgeLabel: string;
  badgeTone: 'emerald' | 'blue' | 'amber' | 'neutral';
  relativeText: string;
  utcIso: string;
}

function pad2(n: number): string {
  return String(n).padStart(2, '0');
}

function kstDayIndex(ms: number): number {
  return Math.floor((ms + KST_OFFSET_MS) / MS_PER_DAY);
}

function formatKstFromDate(date: Date, compact = false): string {
  const kst = new Date(date.getTime() + KST_OFFSET_MS);
  const year = kst.getUTCFullYear();
  const month = kst.getUTCMonth() + 1;
  const day = kst.getUTCDate();
  const weekday = KST_WEEKDAYS[kst.getUTCDay()];
  const hours = pad2(kst.getUTCHours());
  const minutes = pad2(kst.getUTCMinutes());

  if (compact) {
    return `${year}.${pad2(month)}.${pad2(day)} ${hours}:${minutes} KST`;
  }
  return `${year}년 ${month}월 ${day}일 (${weekday}) ${hours}:${minutes} KST`;
}

/** Parses an ISO timestamp string into a valid Date, or returns null when empty/invalid. */
export function parseIsoTimestamp(isoUtc: string | null | undefined): Date | null {
  if (!isoUtc) return null;
  const trimmed = isoUtc.trim();
  if (!trimmed) return null;
  const date = new Date(trimmed);
  if (Number.isNaN(date.getTime())) return null;
  return date;
}

/** Formats an ISO timestamp in deterministic KST (UTC+9) without relying on host ICU locales. */
export function formatKstDateTime(
  isoUtc: string | null | undefined,
  options?: { compact?: boolean },
): string {
  const date = parseIsoTimestamp(isoUtc);
  if (!date) return '기록 없음';
  return formatKstFromDate(date, options?.compact ?? false);
}

/** Formats an ISO timestamp as a KST calendar date (YYYY-MM-DD). */
export function formatKstDate(isoUtc: string | null | undefined): string {
  const date = parseIsoTimestamp(isoUtc);
  if (!date) return '-';
  const kst = new Date(date.getTime() + KST_OFFSET_MS);
  return `${kst.getUTCFullYear()}-${pad2(kst.getUTCMonth() + 1)}-${pad2(kst.getUTCDate())}`;
}

/** Computes KST formatting, calendar-day freshness badge, and relative elapsed text. */
export function getKstRefreshMeta(
  isoUtc: string | null | undefined,
  now: Date = new Date(),
): KstRefreshMeta {
  const target = parseIsoTimestamp(isoUtc);
  if (!target) {
    return {
      valid: false,
      formattedFull: '기록 없음',
      formattedCompact: '기록 없음',
      isTodayKst: false,
      badgeLabel: '갱신 기록 없음',
      badgeTone: 'neutral',
      relativeText: '',
      utcIso: '',
    };
  }

  const diffMs = now.getTime() - target.getTime();
  const dayDiff = kstDayIndex(now.getTime()) - kstDayIndex(target.getTime());

  let isTodayKst = false;
  let badgeLabel: string;
  let badgeTone: KstRefreshMeta['badgeTone'];
  let relativeText: string;

  if (diffMs < -CLOCK_SKEW_TOLERANCE_MS) {
    badgeLabel = '미래 시각 기록';
    badgeTone = 'neutral';
    relativeText = '';
  } else {
    if (dayDiff <= 0) {
      isTodayKst = dayDiff === 0;
      badgeLabel = '오늘 갱신됨';
      badgeTone = 'emerald';
    } else if (dayDiff === 1) {
      badgeLabel = '어제 갱신됨';
      badgeTone = 'blue';
    } else if (dayDiff <= 7) {
      badgeLabel = `${dayDiff}일 전 갱신`;
      badgeTone = 'neutral';
    } else {
      badgeLabel = `${dayDiff}일 전 갱신`;
      badgeTone = 'amber';
    }

    if (diffMs < MS_PER_MINUTE) {
      relativeText = '방금 전';
    } else if (diffMs < MS_PER_HOUR) {
      relativeText = `${Math.floor(diffMs / MS_PER_MINUTE)}분 전`;
    } else if (diffMs < MS_PER_DAY) {
      relativeText = `${Math.floor(diffMs / MS_PER_HOUR)}시간 전`;
    } else {
      relativeText = `${Math.max(1, dayDiff)}일 전`;
    }
  }

  return {
    valid: true,
    formattedFull: formatKstFromDate(target, false),
    formattedCompact: formatKstFromDate(target, true),
    isTodayKst,
    badgeLabel,
    badgeTone,
    relativeText,
    utcIso: target.toISOString().replace(/\.000Z$/, 'Z'),
  };
}

/** Selects the most recent valid refresh timestamp across snapshot, WeeklyDrift, and ReviewQueue. */
export function getPrimaryRefreshTimestamp(
  snapshot: Pick<OpsDashboardSnapshot, 'GeneratedAtUtc' | 'WeeklyDrift' | 'ReviewQueue'>,
): string | null {
  const candidates = [
    snapshot.GeneratedAtUtc,
    snapshot.WeeklyDrift?.generatedAtUtc,
    snapshot.ReviewQueue?.ExportedAt,
  ];

  let latestRaw: string | null = null;
  let latestMs = -Infinity;

  for (const candidate of candidates) {
    const parsed = parseIsoTimestamp(candidate);
    if (!parsed) continue;
    const ms = parsed.getTime();
    if (ms > latestMs) {
      latestMs = ms;
      latestRaw = candidate!;
    }
  }

  return latestRaw;
}
