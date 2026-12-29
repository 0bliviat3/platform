import { PageHeader } from "@/layouts/PageHeader";
import { ApplicationList } from "@/features/application/components/ApplicationList";

export default function ApplicationsPage() {
	return (
		<>
			<PageHeader title="지원" description="지원한 곳의 전형 단계와 다음 일정을 확인합니다." />
			<ApplicationList />
		</>
	);
}
