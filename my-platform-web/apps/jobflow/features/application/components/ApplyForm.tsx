"use client";

import { type SubmitEvent, useId, useState } from "react";
import { getErrorMessage } from "@wan/api";
import { Alert, AlertDescription, Button, Label, TextField } from "@wan/ui";
import { todayIso } from "@/shared/format/datetime";
import { FORM_CONTROL, FORM_SELECT } from "@/shared/styles/form";
import { useCreateApplication } from "../hooks/useApplicationQueries";
import { APPLY_CHANNEL_LABEL, type ApplyChannel } from "../types";

/** 지원 메모 최대 길이. (백엔드 ApplicationCreateReqVo @Size, APPLICATION.MEMO 와 같다) */
const MEMO_MAX_LENGTH = 5000;

/** S12 [지원했어요]. 이 공고로 지원을 등록한다. 지원완료 단계와 기록은 서버가 함께 만든다. */
export function ApplyForm({ postingId, onDone }: { postingId: number; onDone: () => void }) {
	const create = useCreateApplication();
	const [appliedDate, setAppliedDate] = useState(todayIso);
	// "" 은 "선택 안 함". 보낼 때 null 로 바꾼다.
	const [channel, setChannel] = useState<ApplyChannel | "">("");
	const [memo, setMemo] = useState("");
	const channelId = useId();
	const memoId = useId();

	const onSubmit = (e: SubmitEvent<HTMLFormElement>) => {
		e.preventDefault();
		create.mutate(
			{
				postingId,
				appliedDate,
				channel: channel || null,
				memo: memo.trim() || null,
			},
			{ onSuccess: onDone },
		);
	};

	return (
		<form onSubmit={onSubmit} className="space-y-3 rounded-md border border-line p-4">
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
					placeholder="지원하며 남길 내용 (선택)"
					className={FORM_CONTROL}
				/>
			</div>
			{create.error && (
				<Alert variant="destructive">
					<AlertDescription>{getErrorMessage(create.error)}</AlertDescription>
				</Alert>
			)}
			<div className="flex gap-2">
				<Button type="submit" disabled={create.isPending}>
					지원 등록
				</Button>
				<Button type="button" disabled={create.isPending} variant="outline" onClick={onDone}>
					취소
				</Button>
			</div>
		</form>
	);
}
