package com.wan.jobflow.application.mapper;

import com.wan.jobflow.application.enums.ApplyChannel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 지원 등록·수정 값. 등록하면 applicationId 가 채워진다. */
@Getter
@Setter
public class ApplicationParam {
	private Long applicationId;
	private long memberId;
	private long postingId;
	private LocalDate appliedDate;
	private ApplyChannel channel;
	private String memo;
}
