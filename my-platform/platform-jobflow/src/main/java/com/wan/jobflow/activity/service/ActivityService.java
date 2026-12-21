package com.wan.jobflow.activity.service;

import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.activity.mapper.ActivityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 기록 (S12). 공고, 지원, 단계, 문서 서비스가 같이 쓴다. */
@Service
@RequiredArgsConstructor
public class ActivityService {

	private final ActivityMapper activityMapper;

	/** 공고 기록. 데이터를 바꾼 트랜잭션 안에서만 부를 수 있다. (밖에서 부르면 바로 예외) */
	@Transactional(propagation = Propagation.MANDATORY)
	public void recordPosting(long memberId, long postingId, ActivityAction action, ChangedFields changed) {
		String fields = changed == null ? null : changed.joined();
		activityMapper.insert(memberId, ActivityTarget.POSTING, postingId, postingId, action, fields);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void deleteByPosting(long memberId, long postingId) {
		activityMapper.deleteByPosting(memberId, postingId);
	}

	public List<ActivityResVo> findByPosting(long memberId, long postingId, int limit) {
		return activityMapper.findByPosting(memberId, postingId, limit).stream()
			.map(ActivityResVo::from).toList();
	}

	/**
	 * 기록 한 줄. postingId 를 채우면 S12 기록 카드에 같이 나온다. 데이터를 바꾼 트랜잭션 안에서만 부를 수 있다.
	 *
	 * @param changed 수정일 때 바뀐 컬럼. 등록, 삭제는 null
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void record(long memberId, ActivityTarget target, long targetId, Long postingId, ActivityAction action, ChangedFields changed) {
		String fields = changed == null ? null : changed.joined();
		activityMapper.insert(memberId, target, targetId, postingId, action, fields);
	}
}
