import { cn } from "@wan/ui";
import { POSTING_STATUS_LABEL, type PostingCount, type PostingStatusFilter } from "../types";

const TABS: { value: PostingStatusFilter; label: string; count: keyof PostingCount }[] = [
	{ value: "ALL", label: "전체", count: "all" },
	{ value: "INTEREST", label: POSTING_STATUS_LABEL.INTEREST, count: "interest" },
	{ value: "APPLIED", label: POSTING_STATUS_LABEL.APPLIED, count: "applied" },
	{ value: "CLOSED", label: POSTING_STATUS_LABEL.CLOSED, count: "closed" },
];

interface PostingStatusTabsProps {
	value: PostingStatusFilter;
	/** 아직 첫 응답 전이면 없다 */
	counts?: PostingCount;
	onChange: (value: PostingStatusFilter) => void;
}

export function PostingStatusTabs({ value, counts, onChange }: PostingStatusTabsProps) {
	return (
		<div role="tablist" aria-label="공고 상태" className="flex gap-1 border-b border-line">
			{TABS.map((tab) => {
				const selected = tab.value === value;
				return (
					<button
						key={tab.value}
						type="button"
						role="tab"
						aria-selected={selected}
						onClick={() => onChange(tab.value)}
						className={cn(
							"-mb-px border-b-2 px-4 py-2",
							selected
								? "border-primary font-semibold text-primary"
								: "border-transparent text-ink-muted",
						)}
					>
						{tab.label} <span className="text-sm">{counts?.[tab.count] ?? "-"}</span>
					</button>
				);
			})}
		</div>
	);
}
