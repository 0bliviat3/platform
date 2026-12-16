import { PageHeader } from "@/layouts/PageHeader";
import { PostingList } from "@/features/posting/components/PostingList";

export default function PostingsPage() {
	return (
		<>
			<PageHeader title="공고" description="관심 있는 공고를 모아 두고 마감일을 확인합니다." />
			<PostingList />
		</>
	);
}
