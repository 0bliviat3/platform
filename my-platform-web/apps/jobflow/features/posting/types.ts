/** 고용 형태. (백엔드: EmploymentType) */
export type EmploymentType = "FULL_TIME" | "CONTRACT" | "INTERN" | "ETC";
/** 공고 출처. (백엔드: PostingSource) */
export type PostingSource = "WANTED" | "SARAMIN" | "JOBKOREA" | "JUMPIT" | "COMPANY" | "REFERRAL" | "ETC";
/** 공고 상태. 서버가 계산한다. (백엔드: PostingStatus) */
export type PostingStatus = "INTEREST" | "APPLIED" | "CLOSED";
/** 목록 탭. (백엔드: PostingStatusFilter) */
export type PostingStatusFilter = "ALL" | PostingStatus;
/** 정렬. (백엔드: PostingSort) */
export type PostingSort = "LATEST" | "DEADLINE";

export const EMPLOYMENT_TYPE_LABEL: Record<EmploymentType, string> = {
	FULL_TIME: "정규직",
	CONTRACT: "계약직",
	INTERN: "인턴",
	ETC: "기타",
};

export const POSTING_SOURCE_LABEL: Record<PostingSource, string> = {
	WANTED: "원티드",
	SARAMIN: "사람인",
	JOBKOREA: "잡코리아",
	JUMPIT: "점핏",
	COMPANY: "회사 채용 페이지",
	REFERRAL: "지인 추천",
	ETC: "기타",
};

export const POSTING_STATUS_LABEL: Record<PostingStatus, string> = {
	INTEREST: "관심",
	APPLIED: "지원함",
	CLOSED: "마감",
};

/** 목록 한 줄. (백엔드: PostingListItemResVo) 날짜는 "2026-12-31", 날짜시간은 "2026-12-11T14:03:11" */
export interface PostingListItem {
	postingId: number;
	companyName: string;
	jobTitle: string;
	url: string | null;
	employmentType: EmploymentType | null;
	deadlineDate: string | null;
	source: PostingSource | null;
	status: PostingStatus;
	createdAt: string;
}

/** 탭 개수. (백엔드: PostingCountResVo) */
export interface PostingCount {
	all: number;
	interest: number;
	applied: number;
	closed: number;
}

/** 목록 조회 조건. 백엔드 @RequestParam 이름과 같다. */
export interface PostingSearch {
	q?: string;
	status: PostingStatusFilter;
	sort: PostingSort;
	page: number;
	size: number;
}
