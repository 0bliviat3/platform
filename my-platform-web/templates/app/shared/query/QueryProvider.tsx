"use client";

import { useState } from "react";
import type { ReactNode } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ApiError } from "@wan/api";

/** 서버 오류나 연결 실패일 때 다시 시도하는 최대 횟수 */
const MAX_RETRIES = 2;

/**
 * 조회가 실패했을 때 다시 시도할지 정한다.
 * <p>4xx(로그인 필요, 권한 없음, 잘못된 요청)는 다시 해도 같은 결과라서 시도하지 않는다. 특히 401 은 로그인이 만료된 것이라
 * GatewaySession 이 화면을 새로 열어 로그인으로 보낸다. 여기서 다시 시도해도 소용이 없다.
 */
function shouldRetry(failureCount: number, error: unknown): boolean {
	if (error instanceof ApiError && error.status >= 400 && error.status < 500) {
		return false;
	}
	return failureCount < MAX_RETRIES;
}

/**
 * 서버 데이터를 화면에서 관리하는 TanStack Query 를 켠다. 같은 데이터는 저장해 두었다가 다시 쓰고, 로딩과 오류 상태를 대신 관리한다.
 * <p>조회한 데이터는 1분 동안 새것으로 보고 다시 요청하지 않는다. 창으로 돌아왔을 때 그보다 오래됐으면 자동으로 새로 읽는다.
 * <p>사용처: 앱 최상위 레이아웃 (app/layout.tsx)
 */
export function QueryProvider({ children }: { children: ReactNode }) {
	// 화면이 다시 그려져도 같은 저장소를 쓰도록 처음 한 번만 만든다.
	const [queryClient] = useState(
		() =>
			new QueryClient({
				defaultOptions: {
					queries: { retry: shouldRetry, staleTime: 60 * 1000 },
					mutations: { retry: false },
				},
			}),
	);
	return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
}
