import type { ComponentProps } from "react";
import { cn } from "../lib/utils";

/**
 * 공통 입력창. 라벨과 오류 메시지는 TextField 가 함께 보여 주고, 이 컴포넌트는 입력창 하나만 그린다.
 * <p>aria-invalid 가 true 이면 오류 모양이 된다.
 */
export function Input({ className, type, ...rest }: ComponentProps<"input">) {
	return (
		<input
			type={type}
			data-slot="input"
			className={cn(
				"flex h-10 w-full min-w-0 rounded-md border border-input bg-background px-3 py-1 text-base shadow-xs outline-none " +
					"transition-[color,box-shadow] placeholder:text-muted-foreground " +
					"focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50 " +
					"disabled:cursor-not-allowed disabled:opacity-50 " +
					"aria-invalid:border-destructive aria-invalid:ring-destructive/20",
				className,
			)}
			{...rest}
		/>
	);
}
