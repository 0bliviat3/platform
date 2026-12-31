"use client";

import { useState, type SubmitEvent } from "react";
import Link from "next/link";
import { Button, Input, cn } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { Pager, lastPageOf } from "@/shared/components/Pager";
import { FORM_SELECT } from "@/shared/styles/form";
import { useApplications } from "../hooks/useApplicationQueries";
import type { ApplicationSearch, ApplicationSort, ApplicationStatusFilter } from "../types";
import { ApplicationStatusTabs } from "./ApplicationStatusTabs";
import { ApplicationTable } from "./ApplicationTable";

const PAGE_SIZE = 20;

/** S20 지원 목록. 검색어는 [검색] 을 눌렀을 때만 적용한다. */
export function ApplicationList() {
	const [search, setSearch] = useState<ApplicationSearch>({
		status: "ALL",
		sort: "LATEST",
		page: 1,
		size: PAGE_SIZE,
	});

	const [keyword, setKeyword] = useState("");
	const applications = useApplications(search);

	/** 조건이 바뀌면 1페이지로 돌아간다. (3페이지에서 탭을 바꾸면 빈 페이지가 될 수 있어서) */
	const change = (next: Partial<ApplicationSearch>) => setSearch((prev) => ({ ...prev, page: 1, ...next }));

	const submit = (e: SubmitEvent<HTMLFormElement>) => {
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
					onChange={(e) => change({ sort: e.target.value as ApplicationSort })}
					aria-label="정렬"
					className={cn("ml-auto", FORM_SELECT)}
				>
					<option value="LATEST">최근 지원순</option>
					<option value="NEXT_SCHEDULE">다음 일정순</option>
				</select>
				<Button asChild>
					<Link href="/applications/new">지원 등록</Link>
				</Button>
			</div>
			<ApplicationStatusTabs
				value={search.status}
				counts={applications.data?.counts}
				onChange={(status: ApplicationStatusFilter) => change({ status })}
			/>
			<LoadView query={applications}>
				{(page) => (
					<>
						<ApplicationTable items={page.items} />
						<Pager
							page={page.page}
							lastPage={lastPageOf(page.total, page.size)}
							onChange={(p) => setSearch((prev) => ({ ...prev, page: p }))}
						/>
					</>
				)}
			</LoadView>
		</div>
	);
}
