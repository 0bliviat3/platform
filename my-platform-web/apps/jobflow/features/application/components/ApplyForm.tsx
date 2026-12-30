"use client";

import { todayIso } from "@/shared/format/datetime";
import { useCreateApplication } from "../hooks/useApplicationQueries";
import { ApplicationForm } from "./ApplicationForm";

/** S12 [지원했어요]. 이 공고로 지원을 등록한다. 지원완료 단계와 기록은 서버가 함께 만든다. */
export function ApplyForm({ postingId, onDone }: { postingId: number; onDone: () => void }) {
	const create = useCreateApplication();
	return (
		<ApplicationForm
			initial={{ appliedDate: todayIso(), channel: null, memo: null }}
			submitLabel="지원 등록"
			pending={create.isPending}
			error={create.error}
			onSubmit={(request) => create.mutate({ postingId, ...request }, { onSuccess: onDone })}
			onCancel={onDone}
		/>
	);
}
