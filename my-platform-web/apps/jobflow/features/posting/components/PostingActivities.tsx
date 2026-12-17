"use client";

import { Card, CardContent, CardHeader, CardTitle } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { formatMonthDayTime } from "@/shared/format/datetime";
import { usePostingActivities } from "../hooks/usePostingQueries";
import { describeActivity } from "../utils/activity";

/** S12 기록 카드. 최근 20건을 최신순으로 보여 준다. */
export function PostingActivities({ postingId }: { postingId: number }) {
	const activities = usePostingActivities(postingId);
	return (
		<Card>
			<CardHeader>
				<CardTitle>기록</CardTitle>
			</CardHeader>
			<CardContent>
				<LoadView query={activities}>
					{(list) => (
						<ol className="space-y-2">
							{list.map((a) => (
								<li key={a.activityId} className="flex gap-3 text-sm">
									<time dateTime={a.createdAt} className="shrink-0 text-ink-muted">
										{formatMonthDayTime(a.createdAt)}
									</time>
									<span>{describeActivity(a)}</span>
								</li>
							))}
						</ol>
					)}
				</LoadView>
			</CardContent>
		</Card>
	);
}
