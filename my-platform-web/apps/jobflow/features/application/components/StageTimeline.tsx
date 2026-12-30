"use client";

import { useState } from "react";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Card, CardContent, CardHeader, CardTitle, cn } from "@wan/ui";
import { useCreateStage, useDeleteStage, useUpdateStage } from "../hooks/useApplicationQueries";
import { STAGE_RESULT_LABEL, STAGE_TYPE_LABEL, type Stage, type StageResult } from "../types";
import { EMPTY_STAGE_FORM, stageToForm, toStageCreateRequest, toStageUpdateRequest } from "../utils/stageForm";
import { StageForm } from "./StageForm";

const RESULT_STYLE: Record<StageResult, string> = {
	PENDING: "bg-page text-ink-muted",
	PASS: "bg-success-bg text-success",
	FAIL: "bg-danger-bg text-danger",
	WITHDRAWN: "bg-page text-ink-muted",
};

/** S22 전형 단계. 순서대로 보여 주고, 한 번에 한 단계만 수정한다. */
export function StageTimeline({ applicationId, stages }: { applicationId: number; stages: Stage[] }) {
	const create = useCreateStage(applicationId);
	const update = useUpdateStage(applicationId);
	const remove = useDeleteStage(applicationId);
	const [adding, setAdding] = useState(false);
	const [editingId, setEditingId] = useState<number | null>(null);
	// 최종 단계가 있으면 더 추가할 수 없다. (서버 규칙 STAGE_FINAL_EXISTS)
	const hasFinal = stages.some((s) => s.stageType === "FINAL");

	const onDelete = (stage: Stage) => {
		if (!window.confirm(`"${stageTitle(stage)}" 단계를 삭제할까요?`)) return;
		remove.mutate(stage.stageId);
	};

	return (
		<Card>
			<CardHeader>
				<CardTitle>전형 단계</CardTitle>
			</CardHeader>
			<CardContent className="space-y-3">
				<ol className="space-y-3">
					{stages.map((stage) =>
						editingId === stage.stageId ? (
							<li key={stage.stageId}>
								<StageForm
									mode="edit"
									initial={stageToForm(stage)}
									submitLabel="저장"
									pending={update.isPending}
									error={update.error}
									onSubmit={(values) =>
										update.mutate(
											{ stageId: stage.stageId, request: toStageUpdateRequest(values) },
											{ onSuccess: () => setEditingId(null) },
										)
									}
									onCancel={() => {
										update.reset();
										setEditingId(null);
									}}
								/>
							</li>
						) : (
							<li key={stage.stageId} className="rounded-md border border-line p-3">
								<div className="flex flex-wrap items-center gap-2">
									<span className="text-sm text-ink-muted">{stage.sortOrder}</span>
									<span className="font-semibold">{stageTitle(stage)}</span>
									{stage.stageType !== "APPLIED" && (
										<span className={cn("rounded px-2 py-0.5 text-xs", RESULT_STYLE[stage.result])}>
											{STAGE_RESULT_LABEL[stage.result]}
										</span>
									)}
									<div className="ml-auto flex gap-1">
										<Button
											variant="outline"
											size="sm"
											onClick={() => {
												update.reset();
												setEditingId(stage.stageId);
											}}
										>
											수정
										</Button>
										{stage.stageType !== "APPLIED" && (
											<Button
												variant="outline"
												size="sm"
												disabled={remove.isPending}
												onClick={() => onDelete(stage)}
											>
												삭제
											</Button>
										)}
									</div>
								</div>
								{(stage.scheduledDate || stage.location) && (
									<p className="mt-1 text-sm text-ink-muted">
										{[formatSchedule(stage), stage.location].filter(Boolean).join(" · ")}
									</p>
								)}
								{stage.memo && <p className="mt-1 whitespace-pre-wrap text-sm">{stage.memo}</p>}
							</li>
						),
					)}
				</ol>
				{remove.error && (
					<Alert variant="destructive">
						<AlertDescription>{getErrorMessage(remove.error)}</AlertDescription>
					</Alert>
				)}
				{hasFinal ? (
					<p className="text-sm text-ink-muted">최종 단계가 있어 단계를 더 추가할 수 없습니다.</p>
				) : adding ? (
					<StageForm
						mode="create"
						initial={EMPTY_STAGE_FORM}
						submitLabel="추가"
						pending={create.isPending}
						error={create.error}
						onSubmit={(values) => {
							const request = toStageCreateRequest(values);
							if (request) create.mutate(request, { onSuccess: () => setAdding(false) });
						}}
						onCancel={() => {
							create.reset();
							setAdding(false);
						}}
					/>
				) : (
					<Button variant="outline" onClick={() => setAdding(true)}>
						단계 추가
					</Button>
				)}
			</CardContent>
		</Card>
	);
}

/** "면접 · 1차 면접", 이름이 없으면 "면접" */
function stageTitle(stage: Stage): string {
	const type = STAGE_TYPE_LABEL[stage.stageType];
	return stage.stageName ? `${type} · ${stage.stageName}` : type;
}

/** "2027-01-05 14:00", 시간이 없으면 날짜만 */
function formatSchedule(stage: Stage): string | null {
	if (!stage.scheduledDate) return null;
	return stage.scheduledTime ? `${stage.scheduledDate} ${stage.scheduledTime.slice(0, 5)}` : stage.scheduledDate;
}
