package com.wan.jobflow.application.controller;

import com.wan.core.response.CommonResponse;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.application.dto.req.ApplicationCreateReqVo;
import com.wan.jobflow.application.dto.req.ApplicationUpdateReqVo;
import com.wan.jobflow.application.dto.res.ApplicationCountResVo;
import com.wan.jobflow.application.dto.res.ApplicationDetailResVo;
import com.wan.jobflow.application.dto.res.ApplicationIdResVo;
import com.wan.jobflow.application.dto.res.ApplicationListItemResVo;
import com.wan.jobflow.application.enums.ApplicationSort;
import com.wan.jobflow.application.enums.ApplicationStatusFilter;
import com.wan.jobflow.application.service.ApplicationService;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 지원 API (S20, S21, S22). 기획서 12번 지원 표.
 * <p>요청마다 로그인 사용자로 회원 ID 를 찾고(없으면 만든다), 그 ID 로 서비스를 부른다.
 */
@RestController
@RequestMapping("/api/jobflow/applications")
@RequiredArgsConstructor
public class ApplicationController {

	private final MemberService memberService;
	private final ApplicationService applicationService;

	/**
	 * 목록. 보관한 공고의 지원도 나온다 (postingArchived 로 구분).
	 *
	 * @param q      회사명, 직무 검색어
	 * @param status 탭 (ALL, ACTIVE, PASSED, FAILED, WITHDRAWN)
	 * @param sort   정렬 (LATEST, NEXT_SCHEDULE)
	 * @param page   1 부터
	 * @param size   한 페이지 개수 (최대 100)
	 */
	@GetMapping
	public CommonResponse<PageResVo<ApplicationListItemResVo, ApplicationCountResVo>> list(
		@AuthenticationPrincipal AuthenticatedUser user,
		@RequestParam(required = false) String q,
		@RequestParam(defaultValue = "ALL") ApplicationStatusFilter status,
		@RequestParam(defaultValue = "LATEST") ApplicationSort sort,
		@RequestParam(defaultValue = "1") int page,
		@RequestParam(defaultValue = "20") int size) {
		long memberId = memberService.resolve(user);
		return CommonResponse.ok(applicationService.list(memberId, q, status, sort, page, size));
	}

	/** 등록. postingId 와 newPosting 중 하나만 보낸다. 이미 지원한 공고면 409 */
	@PostMapping
	public CommonResponse<ApplicationIdResVo> create(
		@AuthenticationPrincipal AuthenticatedUser user,
		@Valid @RequestBody ApplicationCreateReqVo req) {
		long applicationId = applicationService.create(memberService.resolve(user), req);
		return CommonResponse.ok(new ApplicationIdResVo(applicationId));
	}

	/** 상세. 전형 단계를 순서대로 함께 내려 준다. */
	@GetMapping("/{applicationId}")
	public CommonResponse<ApplicationDetailResVo> detail(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId) {
		return CommonResponse.ok(applicationService.detail(memberService.resolve(user), applicationId));
	}

	/** 수정. 공고는 바꾸지 않는다. 화면은 모든 칸을 보낸다 (빈 칸은 지운다는 뜻) */
	@PutMapping("/{applicationId}")
	public CommonResponse<Void> update(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId,
		@Valid @RequestBody ApplicationUpdateReqVo req) {
		applicationService.update(memberService.resolve(user), applicationId, req);
		return CommonResponse.ok();
	}

	/** 삭제. 전형 단계도 함께 지워지고, 공고는 관심/마감으로 돌아간다. */
	@DeleteMapping("/{applicationId}")
	public CommonResponse<Void> delete(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId) {
		applicationService.delete(memberService.resolve(user), applicationId);
		return CommonResponse.ok();
	}
}
