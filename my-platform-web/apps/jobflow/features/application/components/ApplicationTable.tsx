import Link from "next/link";
import { cn } from "@wan/ui";
import { formatNextSchedule } from "../utils/schedule";
import {
	APPLICATION_STATUS_LABEL,
	APPLY_CHANNEL_LABEL,
	STAGE_TYPE_LABEL,
	type ApplicationListItem,
	type ApplicationStatus,
} from "../types";

const STATUS_STYLE: Record<ApplicationStatus, string> = {
	ACTIVE: "bg-primary/10 text-primary",
	PASSED: "bg-success-bg text-success",
	FAILED: "bg-danger-bg text-danger",
	WITHDRAWN: "bg-page text-ink-muted",
};

export function ApplicationTable({ items }: { items: ApplicationListItem[] }) {
	if (items.length === 0) {
		return <p className="py-12 text-center text-ink-muted">지원 내역이 없습니다.</p>;
	}
	return (
		<table className="w-full text-left">
			<thead className="border-b border-line text-sm text-ink-muted">
				<tr>
					<th className="px-3 py-2">상태</th>
					<th className="px-3 py-2">회사 / 직무</th>
					<th className="px-3 py-2">현재 단계</th>
					<th className="px-3 py-2">다음 일정</th>
					<th className="px-3 py-2">지원일</th>
					<th className="px-3 py-2">경로</th>
				</tr>
			</thead>
			<tbody>
				{items.map((a) => (
					<tr key={a.applicationId} className="border-b border-line">
						<td className="px-3 py-3">
							<span className={cn("rounded px-2 py-0.5 text-sm", STATUS_STYLE[a.status])}>
								{APPLICATION_STATUS_LABEL[a.status]}
							</span>
						</td>
						<td className="px-3 py-3">
							<Link href={`/applications/${a.applicationId}`} className="font-semibold hover:underline">
								{a.companyName}
							</Link>
							{a.postingArchived && (
								<span className="ml-2 rounded bg-page px-1.5 py-0.5 text-xs text-ink-muted">
									보관된 공고
								</span>
							)}
							<p className="text-sm text-ink-muted">{a.jobTitle}</p>
						</td>
						<td className="px-3 py-3">
							{STAGE_TYPE_LABEL[a.currentStageType]}
							{a.currentStageName && <span className="text-ink-muted"> · {a.currentStageName}</span>}
						</td>
						<td className="px-3 py-3">{formatNextSchedule(a.nextScheduleDate)}</td>
						<td className="px-3 py-3">{a.appliedDate.slice(5)}</td>
						<td className="px-3 py-3">{a.channel ? APPLY_CHANNEL_LABEL[a.channel] : "-"}</td>
					</tr>
				))}
			</tbody>
		</table>
	);
}
