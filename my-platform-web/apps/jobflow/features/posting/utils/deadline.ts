const DAY_MS = 86_400_000;

/**
 * 마감일을 목록 표시용 글자로 바꾼다. 상시 → "상시", 오늘 → "오늘 마감", 남음 → "D-3", 지남 → "12-01 마감"
 * <p>날짜만 비교한다. 문자열을 new Date() 로 바로 읽으면 UTC 자정으로 읽혀서 하루가 어긋날 수 있다.
 */
export function formatDeadline(deadlineDate: string | null, today: Date = new Date()): string {
	if (!deadlineDate) return "상시";
	const [y, m, d] = deadlineDate.split("-").map(Number);
	const diff = Math.round(
		(Date.UTC(y, m - 1, d) - Date.UTC(today.getFullYear(), today.getMonth(), today.getDate())) / DAY_MS,
	);
	if (diff < 0) return `${deadlineDate.slice(5)} 마감`;
	if (diff === 0) return "오늘 마감";
	return `D-${diff}`;
}
