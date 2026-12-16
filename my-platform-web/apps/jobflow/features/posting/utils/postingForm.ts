import { ApiError, getErrorMessage } from "@wan/api";
import type { EmploymentType, PostingDetail, PostingSaveRequest, PostingSource } from "../types";

/** 폼 입력값. 입력칸은 항상 문자열이라 "선택 안 함" 은 "" 이다. */
export interface PostingFormValues {
	companyName: string;
	jobTitle: string;
	url: string;
	careerText: string;
	employmentType: EmploymentType | "";
	deadlineDate: string;
	source: PostingSource | "";
	memo: string;
}

export type PostingFormErrors = Partial<Record<keyof PostingFormValues, string>>;

/** 입력칸 최대 길이. 백엔드 PostingSaveReqVo 의 @Size 와 같다. */
export const POSTING_MAX_LENGTH = {
	companyName: 100,
	jobTitle: 200,
	url: 1000,
	careerText: 100,
	memo: 5000,
} as const;

/** 백엔드 PostingSaveReqVo 의 @Pattern 과 같은 규칙. http(s) 주소만 받는다. */
const URL_PATTERN = /^https?:\/\/\S+$/i;

export function isValidUrl(url: string): boolean {
	return URL_PATTERN.test(url);
}

/** 등록은 빈 값, 수정은 상세 값으로 폼을 채운다. */
export function toPostingFormValues(detail?: PostingDetail): PostingFormValues {
	return {
		companyName: detail?.companyName ?? "",
		jobTitle: detail?.jobTitle ?? "",
		url: detail?.url ?? "",
		careerText: detail?.careerText ?? "",
		employmentType: detail?.employmentType ?? "",
		deadlineDate: detail?.deadlineDate ?? "",
		source: detail?.source ?? "",
		memo: detail?.memo ?? "",
	};
}

/** 빈 칸은 null 로 보낸다. 백엔드는 enum, 날짜 칸의 "" 를 읽지 못해 400 을 준다. */
export function toPostingRequest(values: PostingFormValues): PostingSaveRequest {
	const text = (value: string) => value.trim() || null;
	return {
		companyName: values.companyName.trim(),
		jobTitle: values.jobTitle.trim(),
		url: text(values.url),
		careerText: text(values.careerText),
		employmentType: values.employmentType || null,
		deadlineDate: values.deadlineDate || null,
		source: values.source || null,
		memo: text(values.memo),
	};
}

/** 보내기 전 검사. 길이는 입력칸의 maxLength 가 막는다. 최종 판단은 백엔드가 한다. */
export function validatePostingForm(values: PostingFormValues): PostingFormErrors {
	const errors: PostingFormErrors = {};
	if (!values.companyName.trim()) errors.companyName = "회사명을 입력해 주세요.";
	if (!values.jobTitle.trim()) errors.jobTitle = "직무를 입력해 주세요.";
	const url = values.url.trim();
	if (url && !isValidUrl(url)) errors.url = "URL은 http:// 또는 https:// 로 시작해야 합니다.";
	return errors;
}

/**
 * 저장 실패를 입력칸에 붙인다. 백엔드 입력 검사 오류는 "companyName: 공백일 수 없습니다" 처럼 칸 이름으로 시작한다.
 * 칸을 알 수 없는 오류(연결 실패 등)는 field 가 null 이고 폼 위에 보여 준다.
 */
export function toFieldError(error: unknown): { field: keyof PostingFormValues | null; message: string } | null {
	if (!error) return null;
	if (error instanceof ApiError && error.code === "POSTING_URL_DUPLICATED") {
		return {
			field: "url",
			message: error.message,
		};
	}
	const message = getErrorMessage(error);
	const match = message.match(/^(\w+): (.+)$/);
	if (match && match[1] in toPostingFormValues()) {
		return { field: match[1] as keyof PostingFormValues, message: match[2] };
	}
	return { field: null, message };
}
