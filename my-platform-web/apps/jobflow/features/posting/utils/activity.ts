import type { ActivityAction, ActivityItem, ActivityTarget } from "../types";

/** 대상 이름. 문구 앞에 붙인다. 예) "지원 수정", "전형 단계 삭제" */
const TARGET_LABEL: Record<ActivityTarget, string> = {
	POSTING: "공고",
	APPLICATION: "지원",
	STAGE: "전형 단계",
	DOCUMENT: "문서",
};

/** 동작 이름. 대상 이름 뒤에 붙인다. 예) "공고 보관", "전형 단계 결과 입력" */
const ACTION_LABEL: Record<ActivityAction, string> = {
	CREATED: "등록",
	UPDATED: "수정",
	ARCHIVED: "보관",
	DELETED: "삭제",
	RESULT_SET: "결과 입력",
};

/** 대상별 컬럼 이름. (백엔드 각 Service 의 ChangedFields.compare 이름과 같다) MEMO 처럼 이름이 겹쳐도 대상으로 나뉜다. */
const FIELD_LABEL: Record<ActivityTarget, Record<string, string>> = {
	POSTING: {
		COMPANY_NAME: "회사명",
		JOB_TITLE: "직무",
		URL: "URL",
		CAREER_TEXT: "경력",
		EMPLOYMENT_TYPE: "고용 형태",
		DEADLINE_DATE: "마감일",
		SOURCE: "출처",
		MEMO: "메모",
	},
	APPLICATION: {
		APPLIED_DATE: "지원일",
		CHANNEL: "지원 경로",
		MEMO: "메모",
	},
	STAGE: {
		STAGE_NAME: "단계 이름",
		SCHEDULED_DATE: "일정 날짜",
		SCHEDULED_TIME: "일정 시간",
		LOCATION: "장소",
		RESULT: "결과",
		MEMO: "메모",
	},
	DOCUMENT: {},
};

/** 따로 정한 문구. 대상 + 동작 조합으로 만든 말이 어색한 경우만 둔다. */
const SPECIAL: Partial<Record<`${ActivityTarget}:${ActivityAction}`, string>> = {
	"APPLICATION:CREATED": "지원",
	"STAGE:CREATED": "전형 단계 추가",
};

/**
 * 기록 한 줄을 글로 바꾼다.
 * 예) "공고 등록", "공고: 마감일, 메모 수정", "지원", "전형 단계: 일정 날짜 수정", "전형 단계 결과 입력"
 */
export function describeActivity(activity: ActivityItem): string {
	const { targetType, action, changedFields } = activity;
	// 모르는 대상이나 동작(백엔드에 새로 생긴 값)이 와도 화면이 깨지지 않게 코드값을 그대로 쓴다.
	const target = TARGET_LABEL[targetType] ?? targetType;
	const special = SPECIAL[`${targetType}:${action}`];
	if (special) return special;
	if (action === "UPDATED") {
		const labels = FIELD_LABEL[targetType] ?? {};
		// 모르는 컬럼 이름(새 컬럼)은 그대로 보여 준다.
		const fields = changedFields.map((f) => labels[f] ?? f);
		return fields.length > 0 ? `${target}: ${fields.join(", ")} 수정` : `${target} 수정`;
	}
	return `${target} ${ACTION_LABEL[action] ?? action}`;
}
