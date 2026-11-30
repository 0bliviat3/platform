import type { ReactNode } from "react";
import type { UseQueryResult } from "@tanstack/react-query";
import { getErrorMessage } from "@wan/api";

interface LoadViewProps<T> {
	/** useQuery 의 결과 */
	query: Pick<UseQueryResult<T>, "data" | "error" | "isPending">;
	/** 데이터가 준비됐을 때 보여줄 화면 */
	children: (data: T) => ReactNode;
}

/**
 * 로딩 중 / 오류 / 완료 상태를 한 곳에서 보여준다. useQuery 의 결과를 그대로 넘긴다.
 *
 * @example
 * const query = useQuery({ queryKey: ["menus"], queryFn: fetchMenus });
 * <LoadView query={query}>{(menus) => <MenuList menus={menus} />}</LoadView>
 */
export function LoadView<T>({ query, children }: LoadViewProps<T>) {
	if (query.error) {
		return (
			<p className="rounded-md bg-danger-bg p-4 text-danger" role="alert">
				{getErrorMessage(query.error)}
			</p>
		);
	}
	if (query.isPending) {
		return (
			<p className="text-ink-muted" role="status">
				불러오는 중...
			</p>
		);
	}
	return <>{children(query.data as T)}</>;
}
