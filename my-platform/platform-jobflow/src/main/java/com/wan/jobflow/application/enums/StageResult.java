package com.wan.jobflow.application.enums;

import com.wan.common.enums.CodeEnum;

/** 전형 단계 결과. APPLICATION_STAGE.RESULT. WITHDRAWN 은 FINAL 단계에서만 (DB CHECK 도 있음) */
public enum StageResult implements CodeEnum {
	PENDING, PASS, FAIL, WITHDRAWN;

	@Override
	public String value() {
		return name();
	}
}
