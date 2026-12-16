"use client";

import { useState, type SubmitEvent } from "react";
import { Button, Input } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { usePostings } from "../hooks/usePostingQueries";
import type { PostingSearch, PostingSort, PostingStatusFilter } from "../types";
import { PostingStatusTabs } from "./PostingStatusTabs";
import { PostingTable } from "./PostingTable";
import Link from "next/link";

const PAGE_SIZE = 20;

/** S10 공고 목록. 검색어는 [검색] 을 눌렀을 때만 적용한다. (글자마다 요청하지 않게) */
export function PostingList() {
	const [search, setSearch] = useState<PostingSearch>({ status: "ALL", sort: "LATEST", page: 1, size: PAGE_SIZE });
	const [keyword, setKeyword] = useState("");
	const postings = usePostings(search);

	const change = (next: Partial<PostingSearch>) => setSearch((prev) => ({ ...prev, page: 1, ...next }));

	const submit = (e: SubmitEvent) => {
		e.preventDefault();
		change({ q: keyword.trim() });
	};

	return (
		<div className="space-y-4">
			<div className="flex flex-wrap items-center gap-2">
				<form onSubmit={submit} className="flex gap-2" role="search">
					<Input
						value={keyword}
						onChange={(e) => setKeyword(e.target.value)}
						placeholder="회사명, 직무"
						aria-label="검색어"
						maxLength={100}
						className="w-60"
					/>
					<Button type="submit" variant="outline">
						검색
					</Button>
				</form>
				<select
					value={search.sort}
					onChange={(e) => change({ sort: e.target.value as PostingSort })}
					aria-label="정렬"
					className="ml-auto h-10 rounded-md border border-line bg-surface px-3"
				>
					<option value="LATEST">최근 등록순</option>
					<option value="DEADLINE">마감일순</option>
				</select>
				<Button asChild>
					<Link href="/postings/new">공고 등록</Link>
				</Button>
			</div>
			<PostingStatusTabs
				value={search.status}
				counts={postings.data?.counts}
				onChange={(status: PostingStatusFilter) => change({ status })}
			/>
			<LoadView query={postings}>
				{(page) => (
					<>
						<PostingTable items={page.items} />
						<Pager
							page={page.page}
							lastPage={Math.max(1, Math.ceil(page.total / page.size))}
							onChange={(p) => setSearch((prev) => ({ ...prev, page: p }))}
						/>
					</>
				)}
			</LoadView>
		</div>
	);
}

function Pager({ page, lastPage, onChange }: { page: number; lastPage: number; onChange: (page: number) => void }) {
	if (lastPage <= 1) return null;
	return (
		<nav aria-label="페이지" className="flex items-center justify-center gap-3">
			<Button variant="outline" size="sm" disabled={page <= 1} onClick={() => onChange(page - 1)}>
				이전
			</Button>
			<span className="text-sm">
				{page} / {lastPage}
			</span>
			<Button variant="outline" size="sm" disabled={page >= lastPage} onClick={() => onChange(page + 1)}>
				다음
			</Button>
		</nav>
	);
}
