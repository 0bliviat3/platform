package com.wan.jobflow.document.mapper;

import com.wan.jobflow.document.enums.DocType;

/** 문서 목록 조건. 한 사람의 문서는 많아야 수십 개라 페이지를 나누지 않는다. */
public record DocumentSearch(
	long memberId,
	/** null 이면 전체 */
	DocType docType,
	/** true 면 보관한 문서만, false 면 보관하지 않은 문서만 */
	boolean archived
) {
}
