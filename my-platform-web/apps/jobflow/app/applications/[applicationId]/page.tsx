import { Suspense } from "react";
import { PageHeader } from "@/layouts/PageHeader";
import { ApplicationDetailView } from "@/features/application/components/ApplicationDetailView";

export default function ApplicationDetailPage() {
	return (
		<>
			<PageHeader title="지원 상세" />
			{/* useParams 는 요청 때 정해지는 값이라 Suspense 가 필요하다. (cacheComponents) */}
			<Suspense fallback={<p className="text-ink-muted">불러오는 중...</p>}>
				<ApplicationDetailView />
			</Suspense>
		</>
	);
}
