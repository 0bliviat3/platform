import { useId } from "react";
import type { ComponentProps } from "react";
import { Input } from "./Input";
import { Label } from "./Label";

export interface TextFieldProps extends Omit<ComponentProps<"input">, "id"> {
	/** 입력 항목 이름. 화면에 표시되고 입력창과 연결된다 (접근성) */
	label: string;
	/** 입력 방법 안내 문구 */
	hint?: string;
	/** 오류 메시지. 값이 있으면 입력창이 오류 상태로 표시된다 */
	error?: string;
}

/**
 * 공통 텍스트 입력창.
 * <p>라벨, 안내 문구, 오류 메시지를 한 묶음으로 보여준다. 라벨과 입력창은 자동으로 연결되고,
 * 오류가 있으면 보조기기에 알려진다 (aria-invalid, aria-describedby).
 *
 * @example
 * <TextField label="카드번호" hint="숫자 16자리" value={cardNo} onChange={handleChange} error={error} />
 */
export function TextField({ label, hint, error, ...rest }: TextFieldProps) {
	const id = useId();
	const messageId = `${id}-message`;
	const hasMessage = Boolean(error || hint);

	return (
		<div className="flex flex-col gap-2">
			<Label htmlFor={id}>{label}</Label>
			<Input
				id={id}
				aria-invalid={error ? true : undefined}
				aria-describedby={hasMessage ? messageId : undefined}
				{...rest}
			/>
			{error ? (
				<span id={messageId} className="text-sm text-destructive" role="alert">
					{error}
				</span>
			) : hint ? (
				<span id={messageId} className="text-sm text-muted-foreground">
					{hint}
				</span>
			) : null}
		</div>
	);
}
