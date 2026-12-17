"use client";

import { useRouter } from "next/navigation";
import { useCreatePosting } from "../hooks/usePostingQueries";
import { toPostingFormValues } from "../utils/postingForm";
import { PostingForm } from "./PostingForm";

/** S11 공고 등록. 저장하면 새 공고의 상세로 간다. */
export function PostingCreate() {
	const router = useRouter();
	const create = useCreatePosting();
	return (
		<PostingForm
			initial={toPostingFormValues()}
			submitLabel="등록"
			pending={create.isPending}
			error={create.error}
			onSubmit={(request) =>
				create.mutate(request, { onSuccess: ({ postingId }) => router.replace(`/postings/${postingId}`) })
			}
			onCancel={() => router.push("/postings")}
		/>
	);
}
