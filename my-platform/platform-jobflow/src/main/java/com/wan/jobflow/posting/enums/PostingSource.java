package com.wan.jobflow.posting.enums;

import com.wan.common.enums.CodeEnum;

public enum PostingSource implements CodeEnum {
	WANTED, SARAMIN, JOBKOREA, JUMPIT, COMPANY, REFERRAL, ETC;

	@Override
	public String value() {
		return name();
	}
}
