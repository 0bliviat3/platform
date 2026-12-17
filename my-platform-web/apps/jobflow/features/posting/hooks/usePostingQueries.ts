"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
	archivePosting,
	checkPostingUrl,
	createPosting,
	deletePosting,
	getPosting,
	getPostingActivities,
	getPostings,
	updatePosting,
} from "../api/postingApi";
import type { PostingSaveRequest, PostingSearch } from "../types";

/** 공고 쿼리 키. 등록·수정·삭제 후 ["posting"] 하나로 목록과 상세를 모두 새로 읽게 한다. */
export const postingKeys = {
	all: ["posting"] as const,
	lists: ["posting", "list"] as const,
	list: (search: PostingSearch) => ["posting", "list", search] as const,
	detail: (postingId: number) => ["posting", "detail", postingId] as const,
	activities: (postingId: number) => ["posting", "detail", postingId, "activities"] as const,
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

export function usePostingActivities(postingId: number) {
	return useQuery({
		queryKey: postingKeys.activities(postingId),
		queryFn: () => getPostingActivities(postingId),
	});
}

export function useArchivePosting(postingId: number) {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: () => archivePosting(postingId),
		// 상세(보관됨 표시), 기록(ARCHIVED), 목록(빠짐)이 모두 바뀐다.
		onSuccess: () =>
			queryClient.invalidateQueries({
				queryKey: postingKeys.all,
			}),
	});
}

export function useDeletePosting(postingId: number) {
	const queryClient = useQueryClient();
	return useMutation({
		mutationFn: () => deletePosting(postingId),
		// 목록과 중복 확인만 새로 읽는다. 상세까지 새로 읽으면 이동하기 전에 지운 공고를 다시 요청해 404 가 보인다.
		onSuccess: () =>
			Promise.all([
				queryClient.invalidateQueries({
					queryKey: postingKeys.lists,
				}),
				queryClient.invalidateQueries({
					queryKey: ["posting", "check-url"],
				}),
				// 지운 공고의 상세와 기록은 오래됨으로만 표시한다. (지금 떠 있는 상세는 다시 읽지 않는다)
				// 뒤로 가기로 상세나 수정 화면에 돌아오면 그때 다시 읽어 "공고를 찾을 수 없습니다"가 된다.
				queryClient.invalidateQueries({
					queryKey: postingKeys.detail(postingId),
					refetchType: "none",
				}),
			]),
	});
}
