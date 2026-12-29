const DAY_MS = 24 * 60 * 60 * 1000;

/**
 * 다음 일정을 "오늘", "12-31 (D-2)" 처럼 보여 준다. 없으면 "-".
 * 서버가 오늘 이후 일정만 주지만, 자정을 넘겨 화면을 오래 켜 두면 어제 날짜가 남을 수 있어 그때는 날짜만 보여 준다.
 */
export function formatNextSchedule(date: string | null, today: Date = new Date()): string {
	if (!date) return "-";
	const [y, m, d] = date.split("-").map(Number);
	const diff = Math.round(
		(Date.UTC(y, m - 1, d) - Date.UTC(today.getFullYear(), today.getMonth(), today.getDate())) / DAY_MS,
	);
	if (diff === 0) return "오늘";
	if (diff < 0) return date.slice(5);
	return `${date.slice(5)} (D-${diff})`;
}
