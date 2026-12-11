package com.wan.jobflow.posting.dto.req;


import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** POST, PUT /api/jobflow/postings 요청. (화면: features/posting/types.ts 의 PostingSaveReq) */
public record PostingSaveReqVo(
	@NotBlank @Size(max = 100) String companyName,
	@NotBlank @Size(max = 200) String jobTitle,
	// 화면이 <a href={url}> 로 여므로 http(s) 만 받는다. javascript: 같은 주소를 막는다. 빈 값은 허용
	@Size(max = 1000)
	@Pattern(
		regexp = "(?i)^\\s*(https?://\\S+)?\\s*$",
		message = "URL 은 http:// 또는 https:// 로 시작해야 합니다.") String url,
	@Size(max = 100) String careerText,
	EmploymentType employmentType,
	LocalDate deadlineDate,
	PostingSource source,
	@Size(max = 5000) String memo
) {
}
