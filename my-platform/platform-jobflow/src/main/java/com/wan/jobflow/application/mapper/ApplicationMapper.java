package com.wan.jobflow.application.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ApplicationMapper {
	List<ApplicationListRow> findList(ApplicationSearch search);

	long countList(ApplicationSearch search);

	/** 탭 개수. 검색어(q)는 반영하고 탭(status)은 반영하지 않는다. */
	ApplicationCountRow countByStatus(long memberId, String q);

	/** @return 없거나 남의 지원이면 null */
	ApplicationRow findById(long memberId, long applicationId);

	/** 공고에 연결된 지원. 이미 지원했는지(409), 공고 삭제 가능 여부, S12 의 연결된 지원에 쓴다. */
	Long findIdByPostingId(long memberId, long postingId);

	void insert(ApplicationParam param);

	/** @return 찾은 행 수. 0 이면 없거나 남의 지원 */
	int update(ApplicationParam param);

	/** 전형 단계를 먼저 지워야 한다. (FK RESTRICT) */
	int delete(long memberId, long applicationId);

	Long lockPostingId(long memberId, long applicationId);
}
