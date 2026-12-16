import { Suspense } from "react";
import { PageHeader } from "@/layouts/PageHeader";
import { PostingEdit } from "@/features/posting/components/PostingEdit";

export default function PostingEditPage() {
	return (
		<>
			<PageHeader title="공고 수정" />
			{/* useParams 는 요청 때 정해지는 값이라 Suspense 가 필요하다. (cacheComponents) */}
			<Suspense fallback={<p className="text-ink-muted">불러오는 중...</p>}>
				<PostingEdit />
			</Suspense>
		</>
	);
}
