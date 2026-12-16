"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { checkPostingUrl, createPosting, getPosting, getPostings, updatePosting } from "../api/postingApi";
import type { PostingSaveRequest, PostingSearch } from "../types";

/** 공고 쿼리 키. 등록·수정·삭제 후 ["posting"] 하나로 목록과 상세를 모두 새로 읽게 한다. */
export const postingKeys = {
	all: ["posting"] as const,
	list: (search: PostingSearch) => ["posting", "list", search] as const,
	detail: (postingId: number) => ["posting", "detail", postingId] as const,
	checkUrl: (url: string | null) => ["posting", "check-url", url] as const,
};

export function usePostings(search: PostingSearch) {
	return useQuery({
		queryKey: postingKeys.list(search),
		queryFn: () => getPostings(search),
		// 탭이나 페이지를 바꾸는 동안 이전 목록을 그대로 보여 준다. (빈 화면으로 깜빡이지 않게)
		placeholderData: keepPreviousData,
	});
}

export function usePosting(postingId: number) {
	return useQuery({ queryKey: postingKeys.detail(postingId), queryFn: () => getPosting(postingId) });
}

/** url 이 null 이면 요청하지 않는다. (입력칸을 벗어날 때 형식이 맞는 URL 만 넘긴다) */
export function useCheckPostingUrl(url: string | null) {
	return useQuery({
		queryKey: postingKeys.checkUrl(url),
		queryFn: () => checkPostingUrl(url as string),
		enabled: url !== null,
	});
}

export function useCreatePosting() {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: createPosting,
		// 목록, 탭 개수, 중복 확인 결과를 모두 새로 읽게 한다.
		onSuccess: () =>
			queryClient.invalidateQueries({
				queryKey: postingKeys.all,
			}),
	});
}

export function useUpdatePosting(postingId: number) {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: (request: PostingSaveRequest) => updatePosting(postingId, request),
		onSuccess: () =>
			queryClient.invalidateQueries({
				queryKey: postingKeys.all,
			}),
	});
}
