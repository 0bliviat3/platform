import type { ActivityItem } from "../types";

/** 공고 컬럼 이름. (백엔드 PostingService.update 의 ChangedFields.compare 와 같다) */
const POSTING_FIELD_LABEL: Record<string, string> = {
	COMPANY_NAME: "회사명",
	JOB_TITLE: "직무",
	URL: "URL",
	CAREER_TEXT: "경력",
	EMPLOYMENT_TYPE: "고용 형태",
	DEADLINE_DATE: "마감일",
	SOURCE: "출처",
	MEMO: "메모",
};

/** 기록 한 줄을 글로 바꾼다. 예) "공고 등록", "마감일, 메모 수정", "보관" */
export function describeActivity(activity: ActivityItem): string {
	switch (activity.action) {
		case "CREATED":
			return "공고 등록";
		case "UPDATED": {
			// 모르는 이름(새 컬럼)이 와도 화면이 깨지지 않게 그대로 보여 준다.
			const fields = activity.changedFields.map((f) => POSTING_FIELD_LABEL[f] ?? f);
			return fields.length > 0 ? `${fields.join(", ")} 수정` : "수정";
		}
		case "ARCHIVED":
			return "보관";
		default:
			return activity.action;
	}
}
