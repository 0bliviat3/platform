package com.wan.jobflow.application.controller;

import com.wan.core.response.CommonResponse;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.application.dto.req.StageCreateReqVo;
import com.wan.jobflow.application.dto.req.StageUpdateReqVo;
import com.wan.jobflow.application.dto.res.StageIdResVo;
import com.wan.jobflow.application.service.StageService;
import com.wan.jobflow.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 전형 단계 API (S22). 단계 목록은 지원 상세(GET /applications/{applicationId})에 함께 나온다.
 * <p>주소의 applicationId 와 단계가 맞지 않으면 404 다.
 */
@RestController
@RequestMapping("/api/jobflow/applications/{applicationId}/stages")
@RequiredArgsConstructor
public class StageController {

	private final MemberService memberService;
	private final StageService stageService;

	/** 추가. 최종 단계가 있으면 409, 지원완료 종류는 400. result 를 비우면 PENDING */
	@PostMapping
	public CommonResponse<StageIdResVo> create(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId,
		@Valid @RequestBody StageCreateReqVo req) {
		long stageId = stageService.create(memberService.resolve(user), applicationId, req);
		return CommonResponse.ok(new StageIdResVo(stageId));
	}

	/** 수정, 결과 입력. 종류와 순서는 바꾸지 않는다. 포기는 최종 단계에서만 */
	@PutMapping("/{stageId}")
	public CommonResponse<Void> update(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId,
		@PathVariable long stageId,
		@Valid @RequestBody StageUpdateReqVo req) {
		stageService.update(memberService.resolve(user), applicationId, stageId, req);
		return CommonResponse.ok();
	}

	/** 삭제. 지원완료 단계는 409 */
	@DeleteMapping("/{stageId}")
	public CommonResponse<Void> delete(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long applicationId,
		@PathVariable long stageId) {
		stageService.delete(memberService.resolve(user), applicationId, stageId);
		return CommonResponse.ok();
	}

}
