import { cn } from "@wan/ui";

/** 탭 하나. count 는 응답 counts 의 키이다. */
export interface StatusTab<V extends string, C> {
	value: V;
	label: string;
	count: keyof C;
}

interface StatusTabsProps<V extends string, C> {
	/** 화면 낭독기가 읽는 탭 묶음 이름. 예) "공고 상태" */
	label: string;
	tabs: StatusTab<V, C>[];
	value: V;
	/** 아직 첫 응답 전이면 없다 */
	counts?: C;
	onChange: (value: V) => void;
}

/** 목록 위 상태 탭. 탭마다 개수를 함께 보여 준다. */
export function StatusTabs<V extends string, C>({ label, tabs, value, counts, onChange }: StatusTabsProps<V, C>) {
	return (
		<div role="tablist" aria-label={label} className="flex gap-1 overflow-x-auto border-b border-line">
			{tabs.map((tab) => {
				const selected = tab.value === value;
				return (
					<button
						key={tab.value}
						type="button"
						role="tab"
						aria-selected={selected}
						onClick={() => onChange(tab.value)}
						className={cn(
							"-mb-px shrink-0 border-b-2 px-4 py-2",
							selected
								? "border-primary font-semibold text-primary"
								: "border-transparent text-ink-muted",
						)}
					>
						{tab.label} <span className="text-sm">{counts ? String(counts[tab.count]) : "-"}</span>
					</button>
				);
			})}
		</div>
	);
}
