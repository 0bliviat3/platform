import Link from "next/link";
import { cn } from "@wan/ui";
import { formatDeadline } from "../utils/deadline";
import {
	EMPLOYMENT_TYPE_LABEL,
	POSTING_SOURCE_LABEL,
	POSTING_STATUS_LABEL,
	type PostingListItem,
	type PostingStatus,
} from "../types";

const STATUS_STYLE: Record<PostingStatus, string> = {
	INTEREST: "bg-primary/10 text-primary",
	APPLIED: "bg-success-bg text-success",
	CLOSED: "bg-page text-ink-muted",
};

export function PostingTable({ items }: { items: PostingListItem[] }) {
	if (items.length === 0) {
		return <p className="py-12 text-center text-ink-muted">공고가 없습니다.</p>;
	}
	return (
		<table className="w-full text-left">
			<thead className="border-b border-line text-sm text-ink-muted">
				<tr>
					<th className="px-3 py-2">상태</th>
					<th className="px-3 py-2">회사 / 직무</th>
					<th className="px-3 py-2">고용 형태</th>
					<th className="px-3 py-2">출처</th>
					<th className="px-3 py-2">마감</th>
					<th className="px-3 py-2">
						<span className="sr-only">원문</span>
					</th>
				</tr>
			</thead>
			<tbody>
				{items.map((p) => (
					<tr key={p.postingId} className="border-b border-line">
						<td className="px-3 py-3">
							<span className={cn("rounded px-2 py-0.5 text-sm", STATUS_STYLE[p.status])}>
								{POSTING_STATUS_LABEL[p.status]}
							</span>
						</td>
						<td className="px-3 py-3">
							<Link href={`/postings/${p.postingId}`} className="font-semibold hover:underline">
								{p.companyName}
							</Link>
							<p className="text-sm text-ink-muted">{p.jobTitle}</p>
						</td>
						<td className="px-3 py-3">
							{p.employmentType ? EMPLOYMENT_TYPE_LABEL[p.employmentType] : "-"}
						</td>
						<td className="px-3 py-3">{p.source ? POSTING_SOURCE_LABEL[p.source] : "-"}</td>
						<td className="px-3 py-3">{formatDeadline(p.deadlineDate)}</td>
						<td className="px-3 py-3">
							{p.url && (
								<a
									href={p.url}
									target="_blank"
									rel="noopener noreferrer"
									className="text-sm text-primary hover:underline"
								>
									원문
								</a>
							)}
						</td>
					</tr>
				))}
			</tbody>
		</table>
	);
}
