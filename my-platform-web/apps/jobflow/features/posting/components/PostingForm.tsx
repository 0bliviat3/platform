"use client";

import { useId, useState, type ReactNode, type SubmitEvent } from "react";
import Link from "next/link";
import { Alert, AlertDescription, Button, Label, TextField } from "@wan/ui";
import { useCheckPostingUrl } from "../hooks/usePostingQueries";
import { EMPLOYMENT_TYPE_LABEL, POSTING_SOURCE_LABEL, type PostingSaveRequest } from "../types";
import {
	POSTING_MAX_LENGTH,
	isValidUrl,
	toFieldError,
	toPostingRequest,
	validatePostingForm,
	type PostingFormErrors,
	type PostingFormValues,
} from "../utils/postingForm";

const CONTROL = "rounded-md border border-line bg-surface px-3 py-2";

interface PostingFormProps {
	initial: PostingFormValues;
	/** 수정 중인 공고. 중복 URL 확인에서 자기 자신은 뺀다 */
	postingId?: number;
	submitLabel: string;
	pending: boolean;
	/** 저장 실패 (useMutation 의 error) */
	error: unknown;
	onSubmit: (request: PostingSaveRequest) => void;
	onCancel: () => void;
}

/** S11 공고 입력 폼. 등록과 수정이 같이 쓴다. 회사명과 직무만 필수다. */
export function PostingForm({ initial, postingId, submitLabel, pending, error, onSubmit, onCancel }: PostingFormProps) {
	const [values, setValues] = useState(initial);
	const [errors, setErrors] = useState<PostingFormErrors>({});
	// 입력칸을 벗어날 때 확인할 URL. 형식이 맞을 때만 서버에 묻는다.
	const [checkedUrl, setCheckedUrl] = useState<string | null>(null);
	const duplicate = useCheckPostingUrl(checkedUrl);
	const duplicateId =
		duplicate.data?.exists && duplicate.data.postingId !== postingId ? duplicate.data.postingId : null;

	const serverError = toFieldError(error);
	const errorOf = (field: keyof PostingFormValues) =>
		errors[field] ?? (serverError?.field === field ? serverError.message : undefined);

	const set = <K extends keyof PostingFormValues>(field: K, value: PostingFormValues[K]) =>
		setValues((prev) => ({ ...prev, [field]: value }));

	const submit = (e: SubmitEvent) => {
		e.preventDefault();
		const found = validatePostingForm(values);
		setErrors(found);
		if (Object.keys(found).length === 0) onSubmit(toPostingRequest(values));
	};

	return (
		<form onSubmit={submit} noValidate className="max-w-2xl space-y-5">
			{serverError && serverError.field === null && (
				<Alert variant="destructive">
					<AlertDescription>{serverError.message}</AlertDescription>
				</Alert>
			)}
			<TextField
				label="회사명 (필수)"
				value={values.companyName}
				onChange={(e) => set("companyName", e.target.value)}
				maxLength={POSTING_MAX_LENGTH.companyName}
				error={errorOf("companyName")}
			/>
			<TextField
				label="직무 (필수)"
				value={values.jobTitle}
				onChange={(e) => set("jobTitle", e.target.value)}
				maxLength={POSTING_MAX_LENGTH.jobTitle}
				error={errorOf("jobTitle")}
			/>
			<div>
				<TextField
					label="공고 URL"
					type="url"
					value={values.url}
					onChange={(e) => set("url", e.target.value)}
					onBlur={() => {
						const url = values.url.trim();
						setCheckedUrl(url && isValidUrl(url) ? url : null);
					}}
					maxLength={POSTING_MAX_LENGTH.url}
					placeholder="https://"
					hint="입력하면 이미 등록한 공고인지 확인합니다."
					error={errorOf("url")}
				/>
				{duplicateId !== null && (
					<p className="mt-2 text-sm text-danger" role="status">
						이미 등록한 공고입니다.{" "}
						<Link href={`/postings/${duplicateId}`} className="underline">
							그 공고 보기
						</Link>
					</p>
				)}
			</div>

			<div className="grid gap-5 sm:grid-cols-2">
				<SelectField
					label="고용 형태"
					value={values.employmentType}
					options={EMPLOYMENT_TYPE_LABEL}
					onChange={(v) => set("employmentType", v as PostingFormValues["employmentType"])}
				/>
				<SelectField
					label="출처"
					value={values.source}
					options={POSTING_SOURCE_LABEL}
					onChange={(v) => set("source", v as PostingFormValues["source"])}
				/>
				<TextField
					label="경력"
					value={values.careerText}
					onChange={(e) => set("careerText", e.target.value)}
					maxLength={POSTING_MAX_LENGTH.careerText}
					placeholder="예) 3년 이상, 신입"
					error={errorOf("careerText")}
				/>
				<TextField
					label="마감일"
					type="date"
					value={values.deadlineDate}
					onChange={(e) => set("deadlineDate", e.target.value)}
					hint="비워두면 상시 채용입니다."
					error={errorOf("deadlineDate")}
				/>
			</div>
			<Field label="메모" error={errorOf("memo")}>
				{(id) => (
					<textarea
						id={id}
						value={values.memo}
						onChange={(e) => set("memo", e.target.value)}
						maxLength={POSTING_MAX_LENGTH.memo}
						rows={6}
						className={CONTROL}
					/>
				)}
			</Field>
			<div className="flex gap-2">
				<Button type="submit" disabled={pending}>
					{pending ? "저장 중..." : submitLabel}
				</Button>
				<Button type="button" variant="outline" onClick={onCancel}>
					취소
				</Button>
			</div>
		</form>
	);
}

/** 라벨과 입력 부품을 연결한다. TextField 가 없는 select, textarea 에 쓴다. */
function Field({ label, error, children }: { label: string; error?: string; children: (id: string) => ReactNode }) {
	const id = useId();
	return (
		<div className="flex flex-col gap-2">
			<Label htmlFor={id}>{label}</Label>
			{children(id)}
			{error && (
				<span className="text-sm text-destructive" role="alert">
					{error}
				</span>
			)}
		</div>
	);
}

function SelectField({
	label,
	value,
	options,
	onChange,
}: {
	label: string;
	value: string;
	options: Record<string, string>;
	onChange: (value: string) => void;
}) {
	return (
		<Field label={label}>
			{(id) => (
				<select id={id} value={value} onChange={(e) => onChange(e.target.value)} className={`h-10 ${CONTROL}`}>
					<option value="">선택 안 함</option>
					{Object.entries(options).map(([code, name]) => (
						<option key={code} value={code}>
							{name}
						</option>
					))}
				</select>
			)}
		</Field>
	);
}
