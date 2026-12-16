import { api } from "@wan/api";
import type { Page } from "@/shared/types/page";
import type { PostingCount, PostingListItem, PostingSearch } from "../types";

const BASE = "/api/jobflow/postings";

/** 백엔드: GET /api/jobflow/postings */
export function getPostings(search: PostingSearch): Promise<Page<PostingListItem, PostingCount>> {
	return api.get<Page<PostingListItem, PostingCount>>(BASE, { ...search, q: search.q || undefined });
}
