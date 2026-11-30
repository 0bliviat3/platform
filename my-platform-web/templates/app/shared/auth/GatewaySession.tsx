"use client";

import { useEffect } from "react";
import { setUnauthorizedHandler } from "@wan/api";

/**
 * 로그인 만료(401) 처리. 로그인은 앱이 하지 않고 앞단 게이트웨이(Nginx + oauth2-proxy)가 한다.
 * <p>API 가 401 을 주면 게이트웨이의 로그인이 끝난 것이다. 화면을 새로 열면 게이트웨이가 로그인 화면으로 보내고,
 * 로그인이 끝나면 지금 화면으로 돌아온다. 같은 요청을 다시 보내지는 않는다. (false)
 * <p>로컬 개발(next dev)은 게이트웨이가 없고 백엔드가 전체 허용(local)이라 401 이 오지 않는다.
 * <p>사용처: 앱 최상위 레이아웃 (app/layout.tsx)
 */
export function GatewaySession() {
	useEffect(() => {
		let reloading = false;
		setUnauthorizedHandler(async () => {
			// 동시에 여러 요청이 401 을 받아도 한 번만 새로 연다.
			if (!reloading) {
				reloading = true;
				window.location.reload();
			}
			return false;
		});
		return () => setUnauthorizedHandler(null);
	}, []);
	return null;
}
