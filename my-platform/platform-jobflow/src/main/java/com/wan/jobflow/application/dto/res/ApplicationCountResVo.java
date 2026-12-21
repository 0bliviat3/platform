package com.wan.jobflow.application.dto.res;

import com.wan.jobflow.application.mapper.ApplicationCountRow;

/** 지원 목록 탭 개수. 키가 ApplicationStatusFilter 와 같다. */
public record ApplicationCountResVo(
	long all,
	long active,
	long passed,
	long failed,
	long withdrawn
) {

	public static ApplicationCountResVo from(ApplicationCountRow row) {
		return new ApplicationCountResVo(
			row.allCount(),
			row.activeCount(),
			row.passedCount(),
			row.failedCount(),
			row.withdrawnCount()
		);
	}
}
