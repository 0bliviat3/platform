package com.wan.jobflow.document.mapper;

/** 종류 탭 개수. 보관 여부(archived)는 반영하고 종류(docType)는 반영하지 않는다. */
public record DocumentCountRow(
	long allCount,
	long resumeCount,
	long coverLetterCount
) {
}
