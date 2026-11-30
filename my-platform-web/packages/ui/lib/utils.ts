import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * 클래스 이름을 합친다. 조건부 클래스(clsx)를 풀고, 충돌하는 Tailwind 클래스는 뒤의 것을 남긴다.
 * <p>사용처: 공통 UI 컴포넌트와 앱의 화면 부품
 *
 * @example
 * cn("px-4 py-2", active && "bg-primary", className)
 */
export function cn(...inputs: ClassValue[]): string {
	return twMerge(clsx(inputs));
}
