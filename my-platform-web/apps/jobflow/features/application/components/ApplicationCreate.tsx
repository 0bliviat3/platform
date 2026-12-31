"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Alert, AlertDescription, Button, TextField } from "@wan/ui";
import { todayIso } from "@/shared/format/datetime";
import { useCreateApplication } from "../hooks/useApplicationQueries";
import type { ApplicationCreateRequest, ApplicationUpdateRequest } from "../types";
import { ApplicationForm } from "./ApplicationForm";
import { PostingPicker } from "./PostingPicker";

/** 새 공고 칸 최대 길이. (백엔드 NewPostingReqVo @Size, POSTING.COMPANY_NAME, JOB_TITLE 과 같다) */
const COMPANY_NAME_MAX_LENGTH = 100;
const JOB_TITLE_MAX_LENGTH = 200;

/** existing: 등록된 공고에서 고르기, new: 회사명과 직무만 입력 */
type PostingMode = "existing" | "new";

/** S21 지원 등록. 등록된 공고를 고르거나, 회사명과 직무만 입력해 공고와 지원을 함께 만든다. */
export function ApplicationCreate() {
	const router = useRouter();
	const create = useCreateApplication();
	const [mode, setMode] = useState<PostingMode>("existing");
	const [postingId, setPostingId] = useState<number | null>(null);
	const [companyName, setCompanyName] = useState("");
	const [jobTitle, setJobTitle] = useState("");
	const [pickError, setPickError] = useState<string | null>(null);

	const changeMode = (next: PostingMode) => {
		setMode(next);
		setPickError(null);
	};

	const pick = (id: number | null) => {
		setPostingId(id);
		setPickError(null);
	};

	const submit = (request: ApplicationUpdateRequest) => {
		let body: ApplicationCreateRequest;
		if (mode === "existing") {
			// 라디오는 목록이 비면 required 가 걸리지 않아서 직접 확인한다.
			if (postingId === null) {
				setPickError("지원할 공고를 골라 주세요.");
				return;
			}
			body = { ...request, postingId };
		} else {
			body = { ...request, newPosting: { companyName: companyName.trim(), jobTitle: jobTitle.trim() } };
		}
		// replace: 뒤로 가기로 이 등록 화면에 돌아와 같은 지원을 또 만들지 않게 한다.
		create.mutate(body, { onSuccess: ({ applicationId }) => router.replace(`/applications/${applicationId}`) });
	};

	return (
		<ApplicationForm
			initial={{ appliedDate: todayIso(), channel: null, memo: null }}
			submitLabel="지원 등록"
			pending={create.isPending}
			error={create.error}
			onSubmit={submit}
			onCancel={() => router.push("/applications")}
		>
			<fieldset className="space-y-3">
				<legend className="mb-2 text-sm font-medium">공고</legend>
				<div className="flex gap-2">
					<Button
						type="button"
						variant={mode === "existing" ? "default" : "outline"}
						aria-pressed={mode === "existing"}
						onClick={() => changeMode("existing")}
					>
						등록된 공고에서 고르기
					</Button>
					<Button
						type="button"
						variant={mode === "new" ? "default" : "outline"}
						aria-pressed={mode === "new"}
						onClick={() => changeMode("new")}
					>
						새로 입력
					</Button>
				</div>
				{mode === "existing" ? (
					<PostingPicker value={postingId} onChange={pick} />
				) : (
					<div className="space-y-3">
						<TextField
							label="회사명"
							required
							value={companyName}
							maxLength={COMPANY_NAME_MAX_LENGTH}
							onChange={(e) => setCompanyName(e.target.value)}
						/>
						<TextField
							label="직무"
							required
							value={jobTitle}
							maxLength={JOB_TITLE_MAX_LENGTH}
							onChange={(e) => setJobTitle(e.target.value)}
						/>
						<p className="text-sm text-ink-muted">
							공고가 함께 만들어집니다. 마감일, 원문 주소 같은 나머지 정보는 공고 상세에서 채울 수
							있습니다.
						</p>
					</div>
				)}
				{pickError && (
					<Alert variant="destructive">
						<AlertDescription>{pickError}</AlertDescription>
					</Alert>
				)}
			</fieldset>
		</ApplicationForm>
	);
}
