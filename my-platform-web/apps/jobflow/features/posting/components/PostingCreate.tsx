"use client";

import { useRouter } from "next/navigation";
import { useCreatePosting } from "../hooks/usePostingQueries";
import { toPostingFormValues } from "../utils/postingForm";
import { PostingForm } from "./PostingForm";

/** S11 공고 등록. 저장하면 목록으로 간다. (S12 상세를 만들면 새 공고의 상세로 가게 바꾼다) */
export function PostingCreate() {
	const router = useRouter();
	const create = useCreatePosting();
	return (
		<PostingForm
			initial={toPostingFormValues()}
			submitLabel="등록"
			pending={create.isPending}
			error={create.error}
			onSubmit={(request) => create.mutate(request, { onSuccess: () => router.push("/postings") })}
			onCancel={() => router.push("/postings")}
		/>
	);
}
