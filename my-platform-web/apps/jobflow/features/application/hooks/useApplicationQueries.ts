"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { postingKeys } from "@/features/posting/hooks/usePostingQueries";
import {
	createApplication,
	createStage,
	deleteApplication,
	deleteStage,
	getApplication,
	getApplications,
	updateApplication,
	updateStage,
} from "../api/applicationApi";
import type { ApplicationSearch, ApplicationUpdateRequest, StageCreateRequest, StageUpdateRequest } from "../types";

export const applicationKeys = {
	all: ["application"] as const,
	lists: ["application", "list"] as const,
	list: (search: ApplicationSearch) => ["application", "list", search] as const,
	detail: (applicationId: number) => ["application", "detail", applicationId] as const,
};

/**
 * 지원이나 단계가 바뀌면 지원 목록·상세와 공고 쪽을 모두 새로 읽는다.
 * 공고 쪽도 바뀐다: 공고 상태(지원함), 공고 상세의 applicationId, 기록 카드(지원·단계 기록이 공고에 쌓인다).
 */
function useRefreshAll() {
	const queryClient = useQueryClient();
	return () =>
		Promise.all([
			queryClient.invalidateQueries({ queryKey: applicationKeys.all }),
			queryClient.invalidateQueries({ queryKey: postingKeys.all }),
		]);
}

export function useApplications(search: ApplicationSearch) {
	return useQuery({
		queryKey: applicationKeys.list(search),
		queryFn: () => getApplications(search),
		// 탭이나 페이지를 바꾸는 동안 이전 목록을 그대로 보여 준다.
		placeholderData: keepPreviousData,
	});
}

export function useApplication(applicationId: number) {
	return useQuery({
		queryKey: applicationKeys.detail(applicationId),
		queryFn: () => getApplication(applicationId),
	});
}

export function useCreateApplication() {
	const refreshAll = useRefreshAll();
	return useMutation({ mutationFn: createApplication, onSuccess: refreshAll });
}

export function useUpdateApplication(applicationId: number) {
	const refreshAll = useRefreshAll();
	return useMutation({
		mutationFn: (request: ApplicationUpdateRequest) => updateApplication(applicationId, request),
		onSuccess: refreshAll,
	});
}

export function useDeleteApplication(applicationId: number) {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: () => deleteApplication(applicationId),
		// 지금 떠 있는 상세는 다시 읽지 않는다. (이동하기 전에 지운 지원을 다시 요청해 404 가 보이지 않게. 공고 삭제와 같다)
		onSuccess: () =>
			Promise.all([
				queryClient.invalidateQueries({ queryKey: applicationKeys.lists }),
				queryClient.invalidateQueries({ queryKey: postingKeys.all }),
				queryClient.invalidateQueries({ queryKey: applicationKeys.detail(applicationId), refetchType: "none" }),
			]),
	});
}

export function useCreateStage(applicationId: number) {
	const refreshAll = useRefreshAll();
	return useMutation({
		mutationFn: (request: StageCreateRequest) => createStage(applicationId, request),
		onSuccess: refreshAll,
	});
}

export function useUpdateStage(applicationId: number) {
	const refreshAll = useRefreshAll();
	return useMutation({
		mutationFn: ({ stageId, request }: { stageId: number; request: StageUpdateRequest }) =>
			updateStage(applicationId, stageId, request),
		onSuccess: refreshAll,
	});
}

export function useDeleteStage(applicationId: number) {
	const refreshAll = useRefreshAll();
	return useMutation({
		mutationFn: (stageId: number) => deleteStage(applicationId, stageId),
		onSuccess: refreshAll,
	});
}
