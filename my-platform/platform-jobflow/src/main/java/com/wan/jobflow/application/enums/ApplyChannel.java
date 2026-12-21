package com.wan.jobflow.application.enums;

import com.wan.common.enums.CodeEnum;

/** 지원 경로. APPLICATION.CHANNEL */
public enum ApplyChannel implements CodeEnum {
	JOB_SITE, COMPANY_SITE, REFERRAL, ETC;

	@Override
	public String value() {
		return name();
	}
}
