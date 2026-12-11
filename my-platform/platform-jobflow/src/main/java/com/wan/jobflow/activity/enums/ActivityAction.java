package com.wan.jobflow.activity.enums;

import com.wan.common.enums.CodeEnum;

public enum ActivityAction implements CodeEnum {
	CREATED, UPDATED, ARCHIVED, DELETED, RESULT_SET;

	@Override
	public String value() {
		return name();
	}
}
