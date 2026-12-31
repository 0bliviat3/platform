package com.wan.jobflow.document.dto.res;

import com.wan.jobflow.document.mapper.DocumentCountRow;

/** S40 종류 탭 개수 */
public record DocumentCountResVo(
	long all,
	long resume,
	long coverLetter
) {

	public static DocumentCountResVo from(DocumentCountRow row) {
		return new DocumentCountResVo(row.allCount(), row.resumeCount(), row.coverLetterCount());
	}
}
