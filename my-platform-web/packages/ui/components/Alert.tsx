import { cva, type VariantProps } from "class-variance-authority";
import type { ComponentProps } from "react";
import { cn } from "../lib/utils";

const alertVariants = cva("relative w-full rounded-lg border px-4 py-3 text-sm", {
	variants: {
		variant: {
			default: "bg-card text-card-foreground",
			destructive: "border-destructive/30 bg-danger-bg text-destructive",
		},
	},
	defaultVariants: {
		variant: "default",
	},
});

/**
 * 안내와 오류 메시지 상자. 오류에는 variant="destructive" 를 쓴다.
 * <p>role="alert" 라서 나타나면 보조기기가 바로 읽어 준다.
 */
export function Alert({ className, variant, ...rest }: ComponentProps<"div"> & VariantProps<typeof alertVariants>) {
	return <div data-slot="alert" role="alert" className={cn(alertVariants({ variant }), className)} {...rest} />;
}

export function AlertTitle({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="alert-title" className={cn("mb-1 font-medium", className)} {...rest} />;
}

export function AlertDescription({ className, ...rest }: ComponentProps<"div">) {
	return <div data-slot="alert-description" className={cn("text-sm", className)} {...rest} />;
}
