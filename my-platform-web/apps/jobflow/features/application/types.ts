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
