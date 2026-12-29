"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { postingKeys } from "@/features/posting/hooks/usePostingQueries";
import { createApplication, getApplications } from "../api/applicationApi";
import { ApplicationSearch } from "../types";

export const applicationKeys = {
	all: ["application"] as const,
	lists: ["application", "list"] as const,
	list: (search: ApplicationSearch) => ["application", "list", search] as const,
};

export function useApplications(search: ApplicationSearch) {
	return useQuery({
		queryKey: applicationKeys.list(search),
		queryFn: () => getApplications(search),
		// 탭이나 페이지를 바꾸는 동안 이전 목록을 그대로 보여 준다.
		placeholderData: keepPreviousData,
	});
}

export function useCreateApplication() {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: createApplication,
		// 공고 쪽은 상세(applicationId, 상태), 기록(지원), 목록(지원함 탭 개수)이 모두 바뀐다.
		onSuccess: () =>
			Promise.all([
				queryClient.invalidateQueries({
					queryKey: postingKeys.all,
				}),
				queryClient.invalidateQueries({
					queryKey: applicationKeys.all,
				}),
			]),
	});
}
