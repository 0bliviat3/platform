"use client";

import { useParams, useRouter } from "next/navigation";
import { LoadView } from "@/shared/components/LoadView";
import { usePosting, useUpdatePosting } from "../hooks/usePostingQueries";
import { toPostingFormValues } from "../utils/postingForm";
import { PostingForm } from "./PostingForm";

/** S11 공고 수정. 주소의 공고 ID 로 상세를 읽어 폼을 채운다. */
export function PostingEdit() {
	const { postingId } = useParams<{ postingId: string }>();
	const id = Number(postingId);
	const router = useRouter();
	const posting = usePosting(id);
	const update = useUpdatePosting(id);

	return (
		<LoadView query={posting}>
			{(detail) => (
				<PostingForm
					initial={toPostingFormValues(detail)}
					postingId={id}
					submitLabel="저장"
					pending={update.isPending}
					error={update.error}
					onSubmit={(request) =>
						update.mutate(request, {
							onSuccess: () => router.replace(`/postings/${id}`),
						})
					}
					onCancel={() => router.replace(`/postings/${id}`)}
				/>
			)}
		</LoadView>
	);
}
