package com.wan.jobflow.application.enums;

import com.wan.common.enums.CodeEnum;

/** 전형 단계 종류. APPLICATION_STAGE.STAGE_TYPE */
public enum StageType implements CodeEnum {
	APPLIED, DOCUMENT, ASSIGNMENT, INTERVIEW, FINAL, ETC;

	@Override
	public String value() {
		return name();
	}
}
