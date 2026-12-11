package com.wan.jobflow.member.controller;

import com.wan.core.response.CommonResponse;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.member.dto.res.MeResVo;
import com.wan.jobflow.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원 (화면: S50 설정, S51 탈퇴)
 * <p>가입 API 는 없다. 어느 API 든 첫 요청에서 회원이 만들어진다. 로그아웃은 화면이 /oauth2/sign_out 으로 이동한다.
 */
@RestController
@RequestMapping("/api/jobflow/me")
@RequiredArgsConstructor
public class MemberController {

	private final MemberService memberService;

	/**
	 * 내 정보. (데이터 개수는 공고, 지원, 문서 기능이 생기면 추가한다)
	 *
	 * @param user 로그인 사용자 (게이트웨이 헤더, local 은 wan.security.local-user)
	 * @return 이메일, 이름
	 */
	@GetMapping
	public CommonResponse<MeResVo> me(@AuthenticationPrincipal AuthenticatedUser user) {
		return CommonResponse.ok(memberService.me(user));
	}

}
