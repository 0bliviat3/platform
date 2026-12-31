package com.wan.jobflow.document.dto.res;

import java.util.List;

/** GET /documents 응답. 페이지를 나누지 않아 PageResVo 대신 쓴다. */
public record DocumentListResVo(
	List<DocumentListItemResVo> items,
	DocumentCountResVo counts
) {
}
