"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { getPostings } from "../api/postingApi";
import type { PostingSearch } from "../types";

/** 공고 쿼리 키. 등록·수정·삭제 후 ["posting"] 하나로 목록과 상세를 모두 새로 읽게 한다. */
export const postingKeys = {
	all: ["posting"] as const,
	list: (search: PostingSearch) => ["posting", "list", search] as const,
};

export function usePostings(search: PostingSearch) {
	return useQuery({
		queryKey: postingKeys.list(search),
		queryFn: () => getPostings(search),
		// 탭이나 페이지를 바꾸는 동안 이전 목록을 그대로 보여 준다. (빈 화면으로 깜빡이지 않게)
		placeholderData: keepPreviousData,
	});
}
