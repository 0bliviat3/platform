/**
 * 서버가 준 날짜시간 문자열(예: 2026-11-25T14:03:11)을 화면용 "11-25 14:03" 으로 바꾼다.
 * 값이 없거나 형식이 다르면 "-" 를 돌려준다.
 */
export function formatMonthDayTime(value: string | null | undefined): string {
	const match = value?.match(/^\d{4}-(\d{2})-(\d{2})T(\d{2}):(\d{2})/);
	return match ? `${match[1]}-${match[2]} ${match[3]}:${match[4]}` : "-";
}

/**
 * 두 시각 사이의 길이를 "3일 4시간", "2시간 5분", "7분" 처럼 보기 좋게 바꾼다.
 * (둘 다 서버 기준 시각이라 시간대를 따로 맞추지 않는다)
 */
export function formatElapsed(from: string, to: string): string {
	const ms = new Date(to).getTime() - new Date(from).getTime();
	if (!Number.isFinite(ms) || ms < 0) return "-";
	const minutes = Math.floor(ms / 60_000);
	const days = Math.floor(minutes / 1440);
	const hours = Math.floor((minutes % 1440) / 60);
	if (days > 0) return `${days}일 ${hours}시간`;
	if (hours > 0) return `${hours}시간 ${minutes % 60}분`;
	return `${minutes}분`;
}

/** 브라우저 시간대 기준 오늘을 "2026-12-29" 형식으로. (toISOString 은 UTC 라 오전 9시 전에 하루 어긋난다) */
export function todayIso(today: Date = new Date()): string {
	const m = String(today.getMonth() + 1).padStart(2, "0");
	const d = String(today.getDate()).padStart(2, "0");
	return `${today.getFullYear()}-${m}-${d}`;
}
