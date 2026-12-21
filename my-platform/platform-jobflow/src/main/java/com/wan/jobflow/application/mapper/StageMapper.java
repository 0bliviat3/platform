package com.wan.jobflow.application.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StageMapper {

	/** 지원의 전형 단계를 순서대로. 남의 지원이면 빈 목록 */
	List<StageRow> findByApplicationId(long memberId, long applicationId);

	/** @return 없거나, 그 지원의 단계가 아니거나, 남의 단계면 null */
	StageRow findById(long memberId, long applicationId, long stageId);

	/** 다음 순서 번호. 단계가 없으면 1. 동시에 같은 번호를 받으면 UK_STAGE_ORDER 가 하나를 막는다. */
	int nextSortOrder(long memberId, long applicationId);

	boolean existsFinal(long memberId, long applicationId);

	void insert(StageParam param);

	/** 종류(stageType)와 순서는 바꾸지 않는다. @return 찾은 행 수 */
	int update(StageParam param);

	int delete(long memberId, long applicationId, long stageId);

	/** 지원 삭제와 탈퇴 때 단계를 먼저 지운다. */
	int deleteByApplicationId(long memberId, long applicationId);
}
