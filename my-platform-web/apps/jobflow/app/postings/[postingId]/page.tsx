import { Suspense } from "react";
import { PageHeader } from "@/layouts/PageHeader";
import { PostingDetailView } from "@/features/posting/components/PostingDetailView";

export default function PostingDetailPage() {
	return (
		<>
			<PageHeader title="공고 상세" />
			{/* useParams 는 요청 때 정해지는 값이라 Suspense 가 필요하다. (cacheComponents) */}
			<Suspense fallback={<p className="text-ink-muted">불러오는 중...</p>}>
				<PostingDetailView />
			</Suspense>
		</>
	);
}
