package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/** 전형 단계 추가·수정 값. 추가하면 stageId 가 채워진다. sortOrder 는 서비스가 nextSortOrder 로 정한다. */
@Getter
@Setter
public class StageParam {
	private Long stageId;
	private long memberId;
	private long applicationId;
	private StageType stageType;
	private String stageName;
	private int sortOrder;
	private LocalDate scheduledDate;
	private LocalTime scheduledTime;
	private String location;
	private StageResult result;
	private String memo;
}
