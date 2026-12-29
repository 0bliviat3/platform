import { StatusTabs, type StatusTab } from "@/shared/components/StatusTabs";
import { POSTING_STATUS_LABEL, type PostingCount, type PostingStatusFilter } from "../types";

const TABS: StatusTab<PostingStatusFilter, PostingCount>[] = [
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
	return <StatusTabs label="공고 상태" tabs={TABS} value={value} onChange={onChange} counts={counts} />;
}
