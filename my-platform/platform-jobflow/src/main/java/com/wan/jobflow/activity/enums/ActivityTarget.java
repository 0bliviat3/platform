package com.wan.jobflow.activity.enums;

import com.wan.common.enums.CodeEnum;

public enum ActivityTarget implements CodeEnum {
	POSTING, APPLICATION, STAGE, DOCUMENT;

	@Override
	public String value() {
		return name();
	}
}
