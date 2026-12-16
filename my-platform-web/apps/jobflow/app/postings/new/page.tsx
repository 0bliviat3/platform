import { PageHeader } from "@/layouts/PageHeader";
import { PostingCreate } from "@/features/posting/components/PostingCreate";

export default function PostingNewPage() {
	return (
		<>
			<PageHeader title="공고 등록" description="회사명과 직무만 있으면 등록할 수 있습니다." />
			<PostingCreate />
		</>
	);
}
