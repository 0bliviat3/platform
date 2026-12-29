"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { postingKeys } from "@/features/posting/hooks/usePostingQueries";
import { createApplication } from "../api/applicationApi";

export const applicationKeys = {
	all: ["application"] as const,
};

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
