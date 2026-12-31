package com.wan.jobflow.document.enums;

import com.wan.common.enums.CodeEnum;

public enum DocType implements CodeEnum {
	RESUME, COVER_LETTER;

	@Override
	public String value() {
		return name();
	}
}
