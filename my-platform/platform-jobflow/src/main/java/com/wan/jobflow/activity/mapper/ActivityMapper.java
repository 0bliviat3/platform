package com.wan.jobflow.activity.mapper;

import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ActivityMapper {

	/** @param changedFields 바뀐 컬럼 이름 (쉼표로 이음). 생성, 삭제는 null */
	void insert(
		long memberId,
		ActivityTarget targetType,
		long targetId, Long postingId, ActivityAction action, String changedFields);

	/** S12 기록 카드. 최근 것부터 */
	List<ActivityRow> findByPosting(long memberId, long postingId, int limit);

	/** 공고를 지울 때 그 공고의 기록도 지운다. */
	int deleteByPosting(long memberId, long postingId);

}
