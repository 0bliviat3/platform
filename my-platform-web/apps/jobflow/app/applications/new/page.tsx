import { Suspense } from "react";
import { PageHeader } from "@/layouts/PageHeader";
import { ApplicationCreate } from "@/features/application/components/ApplicationCreate";

export default function ApplicationNewPage() {
	return (
		<>
			<PageHeader title="지원 등록" description="공고를 고르거나, 회사명과 직무만 입력해 지원을 기록합니다." />
			{/* 지원일 기본값이 오늘(new Date)이라 요청 때 그려야 한다. Suspense 가 없으면 next build 가 실패한다. (cacheComponents) */}
			<Suspense fallback={<p className="text-ink-muted">불러오는 중...</p>}>
				<ApplicationCreate />
			</Suspense>
		</>
	);
}
