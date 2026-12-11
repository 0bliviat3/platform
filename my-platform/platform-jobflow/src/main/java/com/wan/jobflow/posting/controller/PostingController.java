package com.wan.jobflow.posting.controller;

import com.wan.core.response.CommonResponse;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.dto.res.CheckUrlResVo;
import com.wan.jobflow.posting.dto.res.PostingCountResVo;
import com.wan.jobflow.posting.dto.res.PostingDetailResVo;
import com.wan.jobflow.posting.dto.res.PostingIdResVo;
import com.wan.jobflow.posting.dto.res.PostingListItemResVo;
import com.wan.jobflow.posting.enums.PostingSort;
import com.wan.jobflow.posting.enums.PostingStatusFilter;
import com.wan.jobflow.posting.service.PostingService;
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

import java.util.List;

/**
 * 공고 API (S10, S11, S12). 기획서 12번 공고 표.
 * <p>요청마다 로그인 사용자로 회원 ID 를 찾고(없으면 만든다), 그 ID 로 서비스를 부른다.
 */
@RestController
@RequestMapping("/api/jobflow/postings")
@RequiredArgsConstructor
public class PostingController {

	private final MemberService memberService;
	private final PostingService postingService;

	/**
	 * 목록. 보관한 공고는 빠진다.
	 *
	 * @param q      회사명, 직무 검색어
	 * @param status 탭 (ALL, INTEREST, APPLIED, CLOSED)
	 * @param sort   정렬 (LATEST, DEADLINE)
	 * @param page   1 부터
	 * @param size   한 페이지 개수 (최대 100)
	 */
	@GetMapping
	public CommonResponse<PageResVo<PostingListItemResVo, PostingCountResVo>> list(
		@AuthenticationPrincipal AuthenticatedUser user,
		@RequestParam(required = false) String q,
		@RequestParam(defaultValue = "ALL") PostingStatusFilter status,
		@RequestParam(defaultValue = "LATEST") PostingSort sort,
		@RequestParam(defaultValue = "1") int page,
		@RequestParam(defaultValue = "20") int size) {
		long memberId = memberService.resolve(user);
		return CommonResponse.ok(postingService.list(memberId, q, status, sort, page, size));
	}

	/** 중복 URL 확인. 화면이 URL 입력칸을 벗어날 때 부른다. */
	@GetMapping("/check-url")
	public CommonResponse<CheckUrlResVo> checkUrl(
		@AuthenticationPrincipal AuthenticatedUser user,
		@RequestParam String url) {
		return CommonResponse.ok(postingService.checkUrl(memberService.resolve(user), url));
	}

	/** 등록. 중복 URL 이면 409 */
	@PostMapping
	public CommonResponse<PostingIdResVo> create(
		@AuthenticationPrincipal AuthenticatedUser user,
		@Valid @RequestBody PostingSaveReqVo req) {
    	long postingId = postingService.create(memberService.resolve(user), req);
		return CommonResponse.ok(new PostingIdResVo(postingId));
	}

	@GetMapping("/{postingId}")
	public CommonResponse<PostingDetailResVo> detail(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long postingId) {
		return CommonResponse.ok(postingService.detail(memberService.resolve(user), postingId));
	}

	/** 수정. 화면은 모든 칸을 보낸다 (빈 칸은 지운다는 뜻) */
	@PutMapping("/{postingId}")
	public CommonResponse<Void> update(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long postingId,
		@Valid @RequestBody PostingSaveReqVo req) {
		postingService.update(memberService.resolve(user), postingId, req);
		return CommonResponse.ok();
	}

	/** 삭제. 지원이 있으면 409 (V3) → 화면이 보관을 안내한다 */
	@DeleteMapping("/{postingId}")
	public CommonResponse<Void> delete(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long postingId) {
		postingService.delete(memberService.resolve(user), postingId);
		return CommonResponse.ok();
	}

	@PostMapping("/{postingId}/archive")
	public CommonResponse<Void> archive(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long postingId) {
		postingService.archive(memberService.resolve(user), postingId);
		return CommonResponse.ok();
	}

	/** S12 기록 카드. 최근 20건 */
	@GetMapping("/{postingId}/activities")
	public CommonResponse<List<ActivityResVo>> activities(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long postingId) {
		return CommonResponse.ok(postingService.activities(memberService.resolve(user), postingId));
	}

}
