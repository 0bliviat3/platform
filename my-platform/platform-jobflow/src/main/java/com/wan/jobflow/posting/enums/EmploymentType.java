package com.wan.jobflow.posting.enums;

import com.wan.common.enums.CodeEnum;

/** 고용 형태. POSTING.EMPLOYMENT_TYPE */
public enum EmploymentType implements CodeEnum {
	FULL_TIME, CONTRACT, INTERN, ETC;

	@Override
	public String value() {
		return name();
	}
}
