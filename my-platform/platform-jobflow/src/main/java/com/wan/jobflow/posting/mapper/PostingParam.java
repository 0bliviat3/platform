package com.wan.jobflow.posting.mapper;

import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 공고 등록·수정 값. 등록하면 postingId 가 채워진다. */
@Getter
@Setter
public class PostingParam {
	private Long postingId;
	private long memberId;
	private String companyName;
	private String jobTitle;
	private String url;
	private String careerText;
	private EmploymentType employmentType;
	private LocalDate deadlineDate;
	private PostingSource source;
	private String memo;
}
