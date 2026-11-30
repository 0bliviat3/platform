"use client";

import * as LabelPrimitive from "@radix-ui/react-label";
import type { ComponentProps } from "react";
import { cn } from "../lib/utils";

/** 입력 항목의 이름. 클릭하면 연결된 입력창으로 이동한다. */
export function Label({ className, ...rest }: ComponentProps<typeof LabelPrimitive.Root>) {
	return (
		<LabelPrimitive.Root
			data-slot="label"
			className={cn("text-sm leading-none font-medium select-none peer-disabled:opacity-50", className)}
			{...rest}
		/>
	);
}
