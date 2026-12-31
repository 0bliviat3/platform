package com.wan.jobflow.document.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DocumentMapper {

	/** 최신 버전을 고친 순. 버전이 없는 문서는 없다. (등록할 때 v1 을 같이 만든다) */
	List<DocumentListRow> findList(DocumentSearch search);

	/** 종류 탭 개수. 보관 여부는 반영하고 종류는 반영하지 않는다. */
	DocumentCountRow countByType(long memberId, boolean archived);

	/** @return 없거나 남의 문서면 null */
	DocumentRow findById(long memberId, long documentId);

	/**
	 * 버전을 추가하거나 덮어쓰기 전에 문서 행을 잠근다. 같은 문서의 버전 작업이 차례로 실행된다.
	 *
	 * @return 없거나 남의 문서면 null
	 */
	Long lockById(long memberId, long documentId);

	/** 이 문서의 버전 중 하나라도 지원에 쓰였는가. 삭제 전에 확인한다. (DOCUMENT_IN_USE) */
	boolean existsUsedVersion(long memberId, long documentId);

	void insert(DocumentParam param);

	/** @return 찾은 행 수. 0 이면 없거나 남의 문서 */
	int updateTitle(long memberId, long documentId, String title);

	/** 이미 보관했으면 처음 보관한 시각을 그대로 둔다. @return 찾은 행 수 */
	int archive(long memberId, long documentId);

	/** @return 찾은 행 수 */
	int unarchive(long memberId, long documentId);

	/** 버전을 먼저 지워야 한다. (FK RESTRICT) */
	int delete(long memberId, long documentId);
}
