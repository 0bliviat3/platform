package com.wan.jobflow.document.mapper;

import lombok.Getter;
import lombok.Setter;

/** 버전 추가 값. 추가하면 versionId 가 채워진다. versionNo 는 서비스가 nextVersionNo 로 정한다. */
@Getter
@Setter
public class VersionParam {
	private Long versionId;
	private long memberId;
	private long documentId;
	private int versionNo;
	private String content;
}
