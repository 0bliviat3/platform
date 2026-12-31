"use client";

import { useState, type KeyboardEvent } from "react";
import { Button, Input, cn } from "@wan/ui";
import { LoadView } from "@/shared/components/LoadView";
import { Pager, lastPageOf } from "@/shared/components/Pager";
import { usePostings } from "@/features/posting/hooks/usePostingQueries";
import { POSTING_STATUS_LABEL, type PostingSearch } from "@/features/posting/types";

const PAGE_SIZE = 10;

interface PostingPickerProps {
	value: number | null;
	onChange: (postingId: number | null) => void;
}

/** S21 공고 고르기. 보관하지 않은 공고에서 찾는다. 이미 지원한 공고는 고를 수 없다. */
export function PostingPicker({ value, onChange }: PostingPickerProps) {
	const [keyword, setKeyword] = useState("");
	const [search, setSearch] = useState<PostingSearch>({
		status: "ALL",
		sort: "LATEST",
		page: 1,
		size: PAGE_SIZE,
	});
	const postings = usePostings(search);

	/** 검색하면 1페이지로 가고, 고른 공고를 비운다. (목록에서 사라진 공고가 고른 채로 남지 않게) */
	const apply = () => {
		setSearch((prev) => ({ ...prev, q: keyword.trim(), page: 1 }));
		onChange(null);
	};

	// 바깥이 지원 등록 form 이라 여기서는 form 을 쓰지 않는다. (HTML 은 form 안에 form 을 둘 수 없다)
	// Enter 를 그냥 두면 지원 등록이 제출되므로 막고 검색만 한다.
	const onKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
		if (e.key === "Enter") {
			e.preventDefault();
			apply();
		}
	};

	return (
		<div className="space-y-2">
			<div className="flex gap-2">
				<Input
					value={keyword}
					onChange={(e) => setKeyword(e.target.value)}
					onKeyDown={onKeyDown}
					placeholder="회사명, 직무"
					aria-label="공고 검색어"
					maxLength={100}
					className="w-60"
				/>
				<Button type="button" variant="outline" onClick={apply}>
					검색
				</Button>
			</div>
			<LoadView query={postings}>
				{(page) =>
					page.items.length === 0 ? (
						<p className="py-6 text-center text-ink-muted">
							고를 공고가 없습니다. &quot;새로 입력&quot;으로 지원하세요.
						</p>
					) : (
						<>
							<ul className="divide-y divide-line rounded-md border border-line">
								{page.items.map((p) => {
									const applied = p.status === "APPLIED";

									return (
										<li key={p.postingId}>
											<label
												className={cn(
													"flex items-center gap-3 px-3 py-2 has-checked:bg-accent",
													applied
														? "cursor-not-allowed text-ink-muted"
														: "cursor-pointer hover:bg-accent",
												)}
											>
												<input
													type="radio"
													name="postingId"
													value={p.postingId}
													checked={value === p.postingId}
													disabled={applied}
													onChange={() => onChange(p.postingId)}
												/>
												<span className="font-medium">{p.companyName}</span>
												<span className="text-sm text-ink-muted">{p.jobTitle}</span>
												<span className="ml-auto text-sm text-ink-muted">
													{POSTING_STATUS_LABEL[p.status]}
												</span>
											</label>
										</li>
									);
								})}
							</ul>
							<Pager
								page={page.page}
								lastPage={lastPageOf(page.total, page.size)}
								onChange={(p) => setSearch((prev) => ({ ...prev, page: p }))}
							/>
						</>
					)
				}
			</LoadView>
		</div>
	);
}
