/** 지원 경로. (백엔드: ApplyChannel) */
export type ApplyChannel = "JOB_SITE" | "COMPANY_SITE" | "REFERRAL" | "ETC";

export const APPLY_CHANNEL_LABEL: Record<ApplyChannel, string> = {
	JOB_SITE: "채용 사이트",
	COMPANY_SITE: "회사 홈페이지",
	REFERRAL: "지인 추천",
	ETC: "기타",
};

/** 지원 등록. (백엔드: ApplicationCreateReqVo) 공고 상세에서는 postingId 만 보내고 newPosting 은 보내지 않는다. */
export interface ApplicationCreateRequest {
	postingId: number;
	appliedDate: string;
	channel: ApplyChannel | null;
	memo: string | null;
}

/** 등록 결과. (백엔드: ApplicationIdResVo) */
export interface ApplicationIdResult {
	applicationId: number;
}

/** 지원 상태. 서버가 단계로 계산한다. (백엔드: ApplicationStatus) */
export type ApplicationStatus = "ACTIVE" | "PASSED" | "FAILED" | "WITHDRAWN";

/** 목록 탭. (백엔드: ApplicationStatusFilter) */
export type ApplicationStatusFilter = "ALL" | ApplicationStatus;

/** 정렬. (백엔드: ApplicationSort) */
export type ApplicationSort = "LATEST" | "NEXT_SCHEDULE";

/** 전형 단계 종류. (백엔드: StageType) */
export type StageType = "APPLIED" | "DOCUMENT" | "ASSIGNMENT" | "INTERVIEW" | "FINAL" | "ETC";

export const APPLICATION_STATUS_LABEL: Record<ApplicationStatus, string> = {
	ACTIVE: "진행 중",
	PASSED: "합격",
	FAILED: "불합격",
	WITHDRAWN: "포기",
};

export const STAGE_TYPE_LABEL: Record<StageType, string> = {
	APPLIED: "지원 완료",
	DOCUMENT: "서류",
	ASSIGNMENT: "과제",
	INTERVIEW: "면접",
	FINAL: "최종",
	ETC: "기타",
};

/** 목록 한 줄. (백엔드: ApplicationListItemResVo) */
export interface ApplicationListItem {
	applicationId: number;
	postingId: number;
	companyName: string;
	jobTitle: string;
	appliedDate: string;
	channel: ApplyChannel | null;
	/** 공고를 보관했으면 true. 지원은 목록에 그대로 나온다 */
	postingArchived: boolean;
	/** 마지막 단계. 지원하면 지원 완료 단계가 생기므로 비지 않는다 */
	currentStageType: StageType;
	currentStageName: string | null;
	/** 오늘 이후 가장 가까운 일정. 없으면 null */
	nextScheduleDate: string | null;
	status: ApplicationStatus;
}

/** 탭 개수. (백엔드: ApplicationCountResVo) */
export interface ApplicationCount {
	all: number;
	active: number;
	passed: number;
	failed: number;
	withdrawn: number;
}

/** 목록 조회 조건. 백엔드 @RequestParam 이름과 같다. */
export interface ApplicationSearch {
	q?: string;
	status: ApplicationStatusFilter;
	sort: ApplicationSort;
	page: number;
	size: number;
}
