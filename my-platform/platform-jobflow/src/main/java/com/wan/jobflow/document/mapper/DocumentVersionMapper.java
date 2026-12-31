package com.wan.jobflow.document.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DocumentVersionMapper {

	/** 최신 버전부터. 남의 문서면 빈 목록 */
	List<VersionListRow> findByDocumentId(long memberId, long documentId);

	/** @return 없거나 남의 문서면 null */
	VersionRow findByNo(long memberId, long documentId, int versionNo);

	/**
	 * 다음 버전 번호. 버전이 없으면 1. 남의 문서도 1 이 나오므로 lockById 로 먼저 확인한다.
	 * 동시에 같은 번호를 받으면 UK_VERSION_NO 가 하나를 막는다.
	 */
	int nextVersionNo(long memberId, long documentId);

	/** 지원에 쓰였는가. 쓰였으면 덮어쓸 수 없다. (DOCUMENT_VERSION_LOCKED) */
	boolean isUsed(long memberId, long versionId);

	/** 이 버전을 쓴 지원. 지원일 최신순 */
	List<VersionUsageRow> findApplications(long memberId, long versionId);

	void insert(VersionParam param);

	/** 덮어쓰기. 최신이면서 쓰이지 않은 버전인지는 서비스가 먼저 확인한다. @return 찾은 행 수 */
	int updateContent(long memberId, long documentId, int versionNo, String content);

	/** 문서 삭제와 탈퇴 때 버전을 먼저 지운다. 지원에 쓰인 버전이 있으면 FK 오류 */
	int deleteByDocumentId(long memberId, long documentId);
}
