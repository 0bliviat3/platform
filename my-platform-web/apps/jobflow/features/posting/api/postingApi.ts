import { api } from "@wan/api";
import type { Page } from "@/shared/types/page";
import type {
	CheckUrlResult,
	PostingCount,
	PostingDetail,
	PostingIdResult,
	PostingListItem,
	PostingSaveRequest,
	PostingSearch,
} from "../types";

const BASE = "/api/jobflow/postings";

/** 백엔드: GET /api/jobflow/postings */
export function getPostings(search: PostingSearch): Promise<Page<PostingListItem, PostingCount>> {
	return api.get<Page<PostingListItem, PostingCount>>(BASE, { ...search, q: search.q || undefined });
}

/** 백엔드: GET /api/jobflow/postings/{postingId} */
export function getPosting(postingId: number): Promise<PostingDetail> {
	return api.get<PostingDetail>(`${BASE}/${postingId}`);
}

/** 백엔드: GET /api/jobflow/postings/check-url. URL 의 ? & 는 api.get 이 인코딩한다. */
export function checkPostingUrl(url: string): Promise<CheckUrlResult> {
	return api.get<CheckUrlResult>(`${BASE}/check-url`, { url });
}

/** 백엔드: POST /api/jobflow/postings. 중복 URL 이면 409 POSTING_URL_DUPLICATED */
export function createPosting(request: PostingSaveRequest): Promise<PostingIdResult> {
	return api.post<PostingIdResult>(BASE, request);
}

/** 백엔드: PUT /api/jobflow/postings/{postingId} */
export function updatePosting(postingId: number, request: PostingSaveRequest): Promise<void> {
	return api.put(`${BASE}/${postingId}`, request);
}
