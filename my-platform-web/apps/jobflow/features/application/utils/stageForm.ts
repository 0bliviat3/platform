import type { Stage, StageCreateRequest, StageResult, StageType, StageUpdateRequest } from "../types";

/** 단계 입력칸 길이. (백엔드 StageCreateReqVo, StageUpdateReqVo @Size, V3 컬럼과 같다) */
export const STAGE_MAX_LENGTH = { stageName: 100, location: 500, memo: 5000 } as const;

/** 단계 폼 값. 입력칸은 모두 글자이고, 빈 칸은 "" 이다. 보낼 때 null 로 바꾼다. */
export interface StageFormValues {
	/** 추가할 때만 고른다. "" 은 아직 안 고름 */
	stageType: StageType | "";
	stageName: string;
	scheduledDate: string;
	/** "14:00" */
	scheduledTime: string;
	location: string;
	result: StageResult;
	memo: string;
}

export const EMPTY_STAGE_FORM: StageFormValues = {
	stageType: "",
	stageName: "",
	scheduledDate: "",
	scheduledTime: "",
	location: "",
	result: "PENDING",
	memo: "",
};

/** 수정 폼을 지금 값으로 채운다. 서버 시간 "14:00:00" 을 입력칸 형식 "14:00" 으로 줄인다. */
export function stageToForm(stage: Stage): StageFormValues {
	return {
		stageType: stage.stageType,
		stageName: stage.stageName ?? "",
		scheduledDate: stage.scheduledDate ?? "",
		scheduledTime: stage.scheduledTime?.slice(0, 5) ?? "",
		location: stage.location ?? "",
		result: stage.result,
		memo: stage.memo ?? "",
	};
}

/** 수정 요청. 모든 칸을 보낸다. (PUT 은 전체 교체라 빠진 칸은 지워진다) */
export function toStageUpdateRequest(v: StageFormValues): StageUpdateRequest {
	return {
		stageName: v.stageName.trim() || null,
		scheduledDate: v.scheduledDate || null,
		// 날짜가 없으면 시간도 보내지 않는다. (서버 규칙: 시간은 날짜와 함께)
		scheduledTime: v.scheduledDate ? v.scheduledTime || null : null,
		location: v.location.trim() || null,
		result: v.result,
		memo: v.memo.trim() || null,
	};
}

/** 추가 요청. stageType 을 고르지 않았으면 null (폼에서 막는다) */
export function toStageCreateRequest(v: StageFormValues): StageCreateRequest | null {
	if (!v.stageType) return null;
	return { stageType: v.stageType, ...toStageUpdateRequest(v) };
}

/** 고를 수 있는 결과. 포기는 최종 단계에서만 (서버 규칙 STAGE_WITHDRAWN_NOT_FINAL) */
export function resultOptions(stageType: StageType | ""): StageResult[] {
	return stageType === "FINAL" ? ["PENDING", "PASS", "FAIL", "WITHDRAWN"] : ["PENDING", "PASS", "FAIL"];
}
