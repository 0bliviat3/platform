import { Slot } from "@radix-ui/react-slot";
import { cva, type VariantProps } from "class-variance-authority";
import type { ComponentProps } from "react";
import { cn } from "../lib/utils";

const buttonVariants = cva(
	"inline-flex shrink-0 cursor-pointer items-center justify-center gap-2 whitespace-nowrap rounded-md text-sm font-medium " +
		"transition-all outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 " +
		"disabled:pointer-events-none disabled:opacity-50 [&_svg]:pointer-events-none [&_svg]:shrink-0 " +
		"[&_svg:not([class*='size-'])]:size-4",
	{
		variants: {
			variant: {
				default: "bg-primary text-primary-foreground shadow-xs hover:bg-primary/90",
				// default 와 같다. 이전 이름(primary)을 쓰는 화면이 그대로 동작하도록 남겼다.
				primary: "bg-primary text-primary-foreground shadow-xs hover:bg-primary/90",
				destructive: "bg-destructive text-white shadow-xs hover:bg-destructive/90",
				outline: "border border-input bg-background shadow-xs hover:bg-accent hover:text-accent-foreground",
				secondary: "border border-input bg-background shadow-xs hover:bg-accent hover:text-accent-foreground",
				ghost: "hover:bg-accent hover:text-accent-foreground",
				link: "text-primary underline-offset-4 hover:underline",
			},
			size: {
				default: "h-10 px-4 py-2",
				sm: "h-8 gap-1.5 px-3",
				lg: "h-11 px-6",
				icon: "size-10",
			},
		},
		defaultVariants: {
			variant: "default",
			size: "default",
		},
	},
);

/** 버튼의 종류. default 가 화면의 주된 동작이고, outline·secondary 가 보조 동작이다. */
export type ButtonVariant = NonNullable<VariantProps<typeof buttonVariants>["variant"]>;

export interface ButtonProps extends ComponentProps<"button">, VariantProps<typeof buttonVariants> {
	/** true 이면 버튼 모양을 자식 요소(예: 링크)에 입힌다 */
	asChild?: boolean;
}

/**
 * 공통 버튼.
 * <p>도메인을 알지 못하며, 색상과 크기는 디자인 토큰(tokens.css)을 따른다.
 * 폼 안에서 쓰면 기본 type 은 submit 이므로, 제출이 아닌 동작에는 type="button" 을 지정한다.
 *
 * @example
 * <Button onClick={handleSave}>저장</Button>
 * <Button variant="outline" type="button">취소</Button>
 */
export function Button({ className, variant, size, asChild = false, ...rest }: ButtonProps) {
	const Component = asChild ? Slot : "button";
	return <Component data-slot="button" className={cn(buttonVariants({ variant, size }), className)} {...rest} />;
}
