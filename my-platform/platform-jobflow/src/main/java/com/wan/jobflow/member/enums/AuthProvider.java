package com.wan.jobflow.member.enums;

import com.wan.common.enums.CodeEnum;

/** 로그인 제공자. MEMBER.PROVIDER 에 저장한다. 지금은 oauth2-proxy 의 구글 로그인만 쓴다. */
public enum AuthProvider implements CodeEnum {
	GOOGLE;

	@Override
	public String value() {
		return name();
	}
}
