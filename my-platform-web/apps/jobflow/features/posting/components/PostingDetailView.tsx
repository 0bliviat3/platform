"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Card, CardContent, cn } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { ApplyForm } from "@/features/application/components/ApplyForm";
import { useArchivePosting, useDeletePosting, usePosting } from "../hooks/usePostingQueries";
import { formatDeadline } from "../utils/deadline";
import { EMPLOYMENT_TYPE_LABEL, POSTING_SOURCE_LABEL, POSTING_STATUS_LABEL, type PostingDetail } from "../types";
import { PostingActivities } from "./PostingActivities";

/** S12 공고 상세. 주소의 공고 ID 로 상세와 기록을 읽는다. */
export function PostingDetailView() {
	const { postingId } = useParams<{ postingId: string }>();
	const id = Number(postingId);
	const posting = usePosting(id);

	return (
		<LoadView query={posting}>
			{(detail) => (
				<div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
					<PostingInfo detail={detail} />
					<PostingActivities postingId={detail.postingId} />
				</div>
			)}
		</LoadView>
	);
}

function PostingInfo({ detail }: { detail: PostingDetail }) {
	const router = useRouter();
	const archive = useArchivePosting(detail.postingId);
	const remove = useDeletePosting(detail.postingId);
	const actionError = archive.error ?? remove.error;
	const [applying, setApplying] = useState(false);

	const onDelete = () => {
		if (!window.confirm(`"${detail.companyName}" 공고를 삭제할까요? 기록도 함께 지워집니다.`)) return;
		remove.mutate(undefined, { onSuccess: () => router.replace("/postings") });
	};

	return (
		<Card>
			<CardContent className="space-y-5 pt-6">
				<div className="flex flex-wrap items-start gap-3">
					<div className="min-w-0 flex-1">
						<h2 className="text-lg font-bold">{detail.companyName}</h2>
						<p className="text-ink-muted">{detail.jobTitle}</p>
					</div>
					<span className="rounded bg-primary/10 px-2 py-0.5 text-sm text-primary">
						{POSTING_STATUS_LABEL[detail.status]}
					</span>
					{detail.archived && (
						<span className="rounded bg-page px-2 py-0.5 text-sm text-ink-muted">보관됨</span>
					)}
				</div>
				<dl className="grid grid-cols-[6rem_1fr] gap-y-2 text-sm">
					<dt className="text-ink-muted">마감</dt>
					<dd>
						{detail.deadlineDate ?? "상시"} ({formatDeadline(detail.deadlineDate)})
					</dd>
					<dt className="text-ink-muted">고용 형태</dt>
					<dd>{detail.employmentType ? EMPLOYMENT_TYPE_LABEL[detail.employmentType] : "-"}</dd>
					<dt className="text-ink-muted">경력</dt>
					<dd>{detail.careerText ?? "-"}</dd>
					<dt className="text-ink-muted">출처</dt>
					<dd>{detail.source ? POSTING_SOURCE_LABEL[detail.source] : "-"}</dd>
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
				<section className="border-t border-line pt-4">
					<h3 className="mb-2 text-sm font-semibold">지원</h3>
					{detail.applicationId ? (
						<Link
							href={`/applications/${detail.applicationId}`}
							className="text-sm text-primary hover:underline"
						>
							지원 내역 보기
						</Link>
					) : applying ? (
						<ApplyForm postingId={detail.postingId} onDone={() => setApplying(false)} />
					) : (
						<Button onClick={() => setApplying(true)}>지원했어요</Button>
					)}
				</section>
				{actionError && (
					<Alert variant="destructive">
						<AlertDescription>{getErrorMessage(actionError)}</AlertDescription>
					</Alert>
				)}
				<div className="flex flex-wrap gap-2 border-t border-line pt-4">
					<Button asChild>
						<Link href={`/postings/${detail.postingId}/edit`}>수정</Link>
					</Button>
					{!detail.archived && (
						<Button variant="outline" disabled={archive.isPending} onClick={() => archive.mutate()}>
							보관
						</Button>
					)}
					<Button
						variant="destructive"
						className="ml-auto"
						disabled={remove.isPending || detail.applicationId !== null}
						title={
							detail.applicationId
								? "지원 내역이 있는 공고는 삭제할 수 없습니다. 보관해 주세요."
								: undefined
						}
						onClick={onDelete}
					>
						삭제
					</Button>
				</div>
			</CardContent>
		</Card>
	);
}
