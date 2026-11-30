import type { ComponentProps } from "react";
import { cn } from "../lib/utils";

/** 내용을 묶는 면. Card > CardHeader(CardTitle, CardDescription) + CardContent + CardFooter 순서로 쓴다. */
export function Card({ className, ...rest }: ComponentProps<"div">) {
	return (
		<div
			data-slot="card"
			className={cn(
				"flex flex-col gap-6 rounded-xl border bg-card py-6 text-card-foreground shadow-card",
				className,
			)}
			{...rest}
		/>
	);
}

export function CardHeader({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="card-header" className={cn("flex flex-col gap-1.5 px-6", className)} {...rest} />;
}

export function CardTitle({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="card-title" className={cn("leading-none font-semibold", className)} {...rest} />;
}

export function CardDescription({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="card-description" className={cn("text-sm text-muted-foreground", className)} {...rest} />;
}

export function CardContent({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="card-content" className={cn("px-6", className)} {...rest} />;
}

export function CardFooter({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="card-footer" className={cn("flex items-center px-6", className)} {...rest} />;
}
