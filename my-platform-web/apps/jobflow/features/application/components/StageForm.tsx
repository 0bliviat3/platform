"use client";

import { useId, useState, type SubmitEvent } from "react";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Label, TextField } from "@wan/ui";
import { FORM_CONTROL, FORM_SELECT } from "@/shared/styles/form";
import { STAGE_RESULT_LABEL, STAGE_TYPE_LABEL, type StageResult, type StageType } from "../types";
import { STAGE_MAX_LENGTH, resultOptions, type StageFormValues } from "../utils/stageForm";

/** 추가할 때 고를 수 있는 종류. 지원 완료는 지원 등록 때 서버가 만든다. */
const ADDABLE_TYPES = (Object.keys(STAGE_TYPE_LABEL) as StageType[]).filter((t) => t !== "APPLIED");

interface StageFormProps {
	/** create: 종류를 고른다. edit: 종류는 바꿀 수 없어 글자로만 보여 준다. */
	mode: "create" | "edit";
	initial: StageFormValues;
	submitLabel: string;
	pending: boolean;
	error: Error | null;
	onSubmit: (values: StageFormValues) => void;
	onCancel: () => void;
}

/** 전형 단계 추가·수정 폼 (S22) */
export function StageForm({ mode, initial, submitLabel, pending, error, onSubmit, onCancel }: StageFormProps) {
	const [values, setValues] = useState(initial);
	const typeId = useId();
	const resultId = useId();
	const memoId = useId();

	const set = <K extends keyof StageFormValues>(key: K, value: StageFormValues[K]) =>
		setValues((prev) => ({ ...prev, [key]: value }));

	const changeType = (stageType: StageType | "") =>
		// 최종이 아닌 종류로 바꾸면 포기는 고를 수 없으므로 대기로 되돌린다.
		setValues((prev) => ({
			...prev,
			stageType,
			result: stageType !== "FINAL" && prev.result === "WITHDRAWN" ? "PENDING" : prev.result,
		}));

	const changeDate = (scheduledDate: string) =>
		// 날짜를 지우면 시간도 지운다. (시간만 남으면 서버가 400)
		setValues((prev) => ({ ...prev, scheduledDate, scheduledTime: scheduledDate ? prev.scheduledTime : "" }));

	const submit = (e: SubmitEvent<HTMLFormElement>) => {
		e.preventDefault();
		onSubmit(values);
	};

	// 지원 완료 단계는 결과가 의미 없어 결과 칸을 숨긴다. (서버에는 지금 값 PENDING 을 그대로 보낸다)
	const showResult = values.stageType !== "APPLIED";

	return (
		<form onSubmit={submit} className="space-y-3 rounded-md border border-line p-4">
			{mode === "create" ? (
				<div className="flex flex-col gap-2">
					<Label htmlFor={typeId}>종류</Label>
					<select
						id={typeId}
						required
						value={values.stageType}
						onChange={(e) => changeType(e.target.value as StageType | "")}
						className={FORM_SELECT}
					>
						<option value="">고르세요</option>
						{ADDABLE_TYPES.map((t) => (
							<option key={t} value={t}>
								{STAGE_TYPE_LABEL[t]}
							</option>
						))}
					</select>
				</div>
			) : (
				<p className="text-sm font-semibold">{values.stageType ? STAGE_TYPE_LABEL[values.stageType] : "-"}</p>
			)}
			<TextField
				label="단계 이름"
				value={values.stageName}
				onChange={(e) => set("stageName", e.target.value)}
				maxLength={STAGE_MAX_LENGTH.stageName}
				placeholder="예) 1차 면접, 코딩 테스트"
			/>
			<div className="grid gap-3 sm:grid-cols-2">
				<TextField
					label="날짜"
					type="date"
					value={values.scheduledDate}
					onChange={(e) => changeDate(e.target.value)}
				/>
				<TextField
					label="시간"
					type="time"
					value={values.scheduledTime}
					disabled={!values.scheduledDate}
					onChange={(e) => set("scheduledTime", e.target.value)}
				/>
			</div>
			<TextField
				label="장소"
				value={values.location}
				onChange={(e) => set("location", e.target.value)}
				maxLength={STAGE_MAX_LENGTH.location}
				placeholder="주소 또는 화상 면접 링크"
			/>
			{showResult && (
				<div className="flex flex-col gap-2">
					<Label htmlFor={resultId}>결과</Label>
					<select
						id={resultId}
						value={values.result}
						onChange={(e) => set("result", e.target.value as StageResult)}
						className={FORM_SELECT}
					>
						{resultOptions(values.stageType).map((r) => (
							<option key={r} value={r}>
								{STAGE_RESULT_LABEL[r]}
							</option>
						))}
					</select>
				</div>
			)}
			<div className="flex flex-col gap-2">
				<Label htmlFor={memoId}>메모</Label>
				<textarea
					id={memoId}
					value={values.memo}
					onChange={(e) => set("memo", e.target.value)}
					maxLength={STAGE_MAX_LENGTH.memo}
					rows={3}
					className={FORM_CONTROL}
				/>
			</div>
			{error && (
				<Alert variant="destructive">
					<AlertDescription>{getErrorMessage(error)}</AlertDescription>
				</Alert>
			)}
			<div className="flex gap-2">
				<Button type="submit" disabled={pending}>
					{submitLabel}
				</Button>
				<Button type="button" variant="outline" disabled={pending} onClick={onCancel}>
					취소
				</Button>
			</div>
		</form>
	);
}
