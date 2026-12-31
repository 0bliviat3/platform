import { Button } from "@wan/ui";

/** 목록 아래 [이전] 3 / 10 [다음]. 한 페이지뿐이면 그리지 않는다. */
export function Pager({
	page,
	lastPage,
	onChange,
}: {
	page: number;
	lastPage: number;
	onChange: (page: number) => void;
}) {
	if (lastPage <= 1) return null;
	return (
		<nav aria-label="페이지" className="flex items-center justify-center gap-3">
			<Button type="button" variant="outline" size="sm" disabled={page <= 1} onClick={() => onChange(page - 1)}>
				이전
			</Button>
			<span className="text-sm">
				{page} / {lastPage}
			</span>
			<Button
				type="button"
				variant="outline"
				size="sm"
				disabled={page >= lastPage}
				onClick={() => onChange(page + 1)}
			>
				다음
			</Button>
		</nav>
	);
}

/** 전체 개수와 페이지 크기로 마지막 페이지를 구한다. 0건이어도 1 이다. */
export function lastPageOf(total: number, size: number): number {
	return Math.max(1, Math.ceil(total / size));
}
