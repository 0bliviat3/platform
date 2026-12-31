"use client";

import { useId, useState, type ReactNode, type SubmitEvent } from "react";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Label, TextField } from "@wan/ui";
import { todayIso } from "@/shared/format/datetime";
import { FORM_CONTROL, FORM_SELECT } from "@/shared/styles/form";
import { APPLY_CHANNEL_LABEL, type ApplicationUpdateRequest, type ApplyChannel } from "../types";

/** 지원 메모 최대 길이. (백엔드 ApplicationCreateReqVo, ApplicationUpdateReqVo @Size, APPLICATION.MEMO 와 같다) */
const MEMO_MAX_LENGTH = 5000;

interface ApplicationFormProps {
	/** 처음 값. 등록이면 오늘 날짜와 빈 칸, 수정이면 지금 값 */
	initial: ApplicationUpdateRequest;
	submitLabel: string;
	pending: boolean;
	error: Error | null;
	onSubmit: (request: ApplicationUpdateRequest) => void;
	onCancel: () => void;
	/** 지원일 위에 넣을 칸. S21 의 공고 고르기 */
	children?: ReactNode;
}

/** 지원일, 지원 경로, 메모 입력. [지원했어요](S12), 지원 수정(S22), 지원 등록(S21)이 같이 쓴다. */
export function ApplicationForm({
	initial,
	submitLabel,
	pending,
	error,
	onSubmit,
	onCancel,
	children,
}: ApplicationFormProps) {
	const [appliedDate, setAppliedDate] = useState(initial.appliedDate);
	// "" 은 "선택 안 함". 보낼 때 null 로 바꾼다.
	const [channel, setChannel] = useState<ApplyChannel | "">(initial.channel ?? "");
	const [memo, setMemo] = useState(initial.memo ?? "");
	const channelId = useId();
	const memoId = useId();

	const submit = (e: SubmitEvent<HTMLFormElement>) => {
		e.preventDefault();
		onSubmit({ appliedDate, channel: channel || null, memo: memo.trim() || null });
	};

	return (
		<form onSubmit={submit} className="space-y-3 rounded-md border border-line p-4">
			{children}
			<TextField
				label="지원일"
				type="date"
				required
				value={appliedDate}
				max={todayIso()}
				onChange={(e) => setAppliedDate(e.target.value)}
			/>
			<div className="flex flex-col gap-2">
				<Label htmlFor={channelId}>지원 경로</Label>
				<select
					id={channelId}
					value={channel}
					onChange={(e) => setChannel(e.target.value as ApplyChannel | "")}
					className={FORM_SELECT}
				>
					<option value="">선택 안 함</option>
					{Object.entries(APPLY_CHANNEL_LABEL).map(([code, name]) => (
						<option key={code} value={code}>
							{name}
						</option>
					))}
				</select>
			</div>
			<div className="flex flex-col gap-2">
				<Label htmlFor={memoId}>메모</Label>
				<textarea
					id={memoId}
					value={memo}
					onChange={(e) => setMemo(e.target.value)}
					maxLength={MEMO_MAX_LENGTH}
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
