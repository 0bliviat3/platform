import { api } from "@wan/api";
import type { Page } from "@/shared/types/page";
import type {
	ApplicationCount,
	ApplicationCreateRequest,
	ApplicationDetail,
	ApplicationIdResult,
	ApplicationListItem,
	ApplicationSearch,
	ApplicationUpdateRequest,
	StageCreateRequest,
	StageIdResult,
	StageUpdateRequest,
} from "../types";

const BASE = "/api/jobflow/applications";

/** 백엔드: POST /api/jobflow/applications. 이미 지원했으면 409 APPLICATION_ALREADY_EXISTS */
export function createApplication(request: ApplicationCreateRequest): Promise<ApplicationIdResult> {
	return api.post<ApplicationIdResult>(BASE, request);
}

/** 백엔드: GET /api/jobflow/applications */
export function getApplications(search: ApplicationSearch): Promise<Page<ApplicationListItem, ApplicationCount>> {
	return api.get<Page<ApplicationListItem, ApplicationCount>>(BASE, { ...search, q: search.q || undefined });
}

/** 백엔드: GET /api/jobflow/applications/{applicationId} */
export function getApplication(applicationId: number): Promise<ApplicationDetail> {
	return api.get<ApplicationDetail>(`${BASE}/${applicationId}`);
}

/** 백엔드: PUT /api/jobflow/applications/{applicationId} */
export function updateApplication(applicationId: number, request: ApplicationUpdateRequest): Promise<void> {
	return api.put(`${BASE}/${applicationId}`, request);
}

/** 백엔드: DELETE /api/jobflow/applications/{applicationId}. 단계도 같이 지워진다. 공고는 남는다. */
export function deleteApplication(applicationId: number): Promise<void> {
	return api.delete(`${BASE}/${applicationId}`);
}

/** 백엔드: POST /api/jobflow/applications/{applicationId}/stages. 최종 단계가 이미 있으면 409 STAGE_FINAL_EXISTS */
export function createStage(applicationId: number, request: StageCreateRequest): Promise<StageIdResult> {
	return api.post<StageIdResult>(`${BASE}/${applicationId}/stages`, request);
}

/** 백엔드: PUT /api/jobflow/applications/{applicationId}/stages/{stageId}. 종류는 바꾸지 않는다. */
export function updateStage(applicationId: number, stageId: number, request: StageUpdateRequest): Promise<void> {
	return api.put(`${BASE}/${applicationId}/stages/${stageId}`, request);
}

/** 백엔드: DELETE /api/jobflow/applications/{applicationId}/stages/{stageId}. 지원 완료 단계는 409 STAGE_APPLIED_LOCKED */
export function deleteStage(applicationId: number, stageId: number): Promise<void> {
	return api.delete(`${BASE}/${applicationId}/stages/${stageId}`);
}
