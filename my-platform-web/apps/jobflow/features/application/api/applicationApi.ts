import { api } from "@wan/api";
import type { Page } from "@/shared/types/page";
import type {
	ApplicationCount,
	ApplicationCreateRequest,
	ApplicationIdResult,
	ApplicationListItem,
	ApplicationSearch,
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
