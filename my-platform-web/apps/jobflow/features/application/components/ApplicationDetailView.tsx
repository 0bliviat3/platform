"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Card, CardContent, cn } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { PostingActivities } from "@/features/posting/components/PostingActivities";
import { useApplication, useDeleteApplication, useUpdateApplication } from "../hooks/useApplicationQueries";
import { APPLY_CHANNEL_LABEL, type ApplicationDetail } from "../types";
import { ApplicationForm } from "./ApplicationForm";
import { ApplicationStatusBadge } from "./ApplicationStatusBadge";
import { StageTimeline } from "./StageTimeline";

/** S22 지원 상세. 주소의 지원 ID 로 상세를 읽는다. 기록은 공고의 기록을 그대로 보여 준다. */
export function ApplicationDetailView() {
	const { applicationId } = useParams<{ applicationId: string }>();
	const application = useApplication(Number(applicationId));

	return (
		<LoadView query={application}>
			{(detail) => (
				<div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
					<div className="space-y-6">
						<ApplicationInfo detail={detail} />
						<StageTimeline applicationId={detail.applicationId} stages={detail.stages} />
					</div>
					<PostingActivities postingId={detail.postingId} />
				</div>
			)}
		</LoadView>
	);
}

function ApplicationInfo({ detail }: { detail: ApplicationDetail }) {
	const router = useRouter();
	const update = useUpdateApplication(detail.applicationId);
	const remove = useDeleteApplication(detail.applicationId);
	const [editing, setEditing] = useState(false);

	const onDelete = () => {
		if (!window.confirm(`"${detail.companyName}" 지원을 삭제할까요? 전형 단계도 함께 지워지고, 공고는 남습니다.`))
			return;
		remove.mutate(undefined, { onSuccess: () => router.replace("/applications") });
	};

	return (
		<Card>
			<CardContent className="space-y-5 pt-6">
				<div className="flex flex-wrap items-start gap-3">
					<div className="min-w-0 flex-1">
						<h2 className="text-lg font-bold">
							<Link href={`/postings/${detail.postingId}`} className="hover:underline">
								{detail.companyName}
							</Link>
						</h2>
						<p className="text-ink-muted">{detail.jobTitle}</p>
					</div>
					<ApplicationStatusBadge status={detail.status} />
					{detail.postingArchived && (
						<span className="rounded bg-page px-2 py-0.5 text-sm text-ink-muted">보관된 공고</span>
					)}
				</div>
				{editing ? (
					<ApplicationForm
						initial={{ appliedDate: detail.appliedDate, channel: detail.channel, memo: detail.memo }}
						submitLabel="저장"
						pending={update.isPending}
						error={update.error}
						onSubmit={(request) => update.mutate(request, { onSuccess: () => setEditing(false) })}
						onCancel={() => {
							update.reset();
							setEditing(false);
						}}
					/>
				) : (
					<>
						<dl className="grid grid-cols-[6rem_1fr] gap-y-2 text-sm">
							<dt className="text-ink-muted">지원일</dt>
							<dd>{detail.appliedDate}</dd>
							<dt className="text-ink-muted">지원 경로</dt>
							<dd>{detail.channel ? APPLY_CHANNEL_LABEL[detail.channel] : "-"}</dd>
							<dt className="text-ink-muted">원문</dt>
							<dd className="min-w-0 break-all">
								{detail.url ? (
									<a
										href={detail.url}
										target="_blank"
										rel="noopener noreferrer"
										className="text-primary hover:underline"
									>
										{detail.url}
									</a>
								) : (
									"-"
								)}
							</dd>
						</dl>
						<section>
							<h3 className="mb-2 text-sm font-semibold">메모</h3>
							<p className={cn("whitespace-pre-wrap text-sm", !detail.memo && "text-ink-muted")}>
								{detail.memo ?? "메모가 없습니다."}
							</p>
						</section>
					</>
				)}
				{remove.error && (
					<Alert variant="destructive">
						<AlertDescription>{getErrorMessage(remove.error)}</AlertDescription>
					</Alert>
				)}
				{!editing && (
					<div className="flex flex-wrap gap-2 border-t border-line pt-4">
						<Button onClick={() => setEditing(true)}>수정</Button>
						<Button
							variant="destructive"
							className="ml-auto"
							disabled={remove.isPending}
							onClick={onDelete}
						>
							삭제
						</Button>
					</div>
				)}
			</CardContent>
		</Card>
	);
}
