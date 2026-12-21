package com.wan.jobflow.application.enums;

/** 지원의 현재 상태. 저장하지 않고 ApplicationMapper.xml 의 appSummary 에서 계산한다. (기획서 "지원의 현재 상태") */
public enum ApplicationStatus {
	ACTIVE, PASSED, FAILED, WITHDRAWN;
}
