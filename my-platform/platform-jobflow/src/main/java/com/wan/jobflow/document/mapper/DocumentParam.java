package com.wan.jobflow.document.mapper;

import com.wan.jobflow.document.enums.DocType;
import lombok.Getter;
import lombok.Setter;

/** 문서 등록 값. 등록하면 documentId 가 채워진다. 이름 변경은 updateTitle 로 한다. */
@Getter
@Setter
public class DocumentParam {
	private Long documentId;
	private long memberId;
	private DocType docType;
	private String title;
}
