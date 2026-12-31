package com.wan.jobflow.document.controller;

import com.wan.core.response.CommonResponse;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.document.dto.req.DocumentCreateReqVo;
import com.wan.jobflow.document.dto.req.DocumentTitleReqVo;
import com.wan.jobflow.document.dto.req.VersionContentReqVo;
import com.wan.jobflow.document.dto.res.DocumentDetailResVo;
import com.wan.jobflow.document.dto.res.DocumentIdResVo;
import com.wan.jobflow.document.dto.res.DocumentListResVo;
import com.wan.jobflow.document.dto.res.VersionDetailResVo;
import com.wan.jobflow.document.dto.res.VersionNoResVo;
import com.wan.jobflow.document.enums.DocType;
import com.wan.jobflow.document.service.DocumentService;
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
 * 문서 API (S40, S41). 기획서 12번 문서 표.
 * <p>요청마다 로그인 사용자로 회원 ID 를 찾고(없으면 만든다), 그 ID 로 서비스를 부른다.
 * <p>본문(content)은 버전 하나를 볼 때(GET .../versions/{versionNo})만 내려준다.
 */
@RestController
@RequestMapping("/api/jobflow/documents")
@RequiredArgsConstructor
public class DocumentController {

	private final MemberService memberService;
	private final DocumentService documentService;

	/**
	 * 목록. 페이지를 나누지 않는다.
	 *
	 * @param docType  종류 (RESUME, COVER_LETTER). 비우면 전체
	 * @param archived true 면 보관한 문서만
	 */
	@GetMapping
	public CommonResponse<DocumentListResVo> list(
		@AuthenticationPrincipal AuthenticatedUser user,
		@RequestParam(required = false) DocType docType,
		@RequestParam(defaultValue = "false") boolean archived) {
		return CommonResponse.ok(documentService.list(memberService.resolve(user), docType, archived));
	}

	/** 등록. v1 까지 만든다. */
	@PostMapping
	public CommonResponse<DocumentIdResVo> create(
		@AuthenticationPrincipal AuthenticatedUser user,
		@Valid @RequestBody DocumentCreateReqVo req) {
		long documentId = documentService.create(memberService.resolve(user), req);
		return CommonResponse.ok(new DocumentIdResVo(documentId));
	}

	/** 문서 정보와 버전 목록 (본문 제외) */
	@GetMapping("/{documentId}")
	public CommonResponse<DocumentDetailResVo> detail(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId) {
		return CommonResponse.ok(documentService.detail(memberService.resolve(user), documentId));
	}

	/** 이름 변경 */
	@PutMapping("/{documentId}")
	public CommonResponse<Void> rename(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId,
		@Valid @RequestBody DocumentTitleReqVo req) {
		documentService.rename(memberService.resolve(user), documentId, req.title());
		return CommonResponse.ok();
	}

	/** 삭제. 지원에 쓰인 버전이 있으면 409 → 화면이 보관을 안내한다 */
	@DeleteMapping("/{documentId}")
	public CommonResponse<Void> delete(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId) {
		documentService.delete(memberService.resolve(user), documentId);
		return CommonResponse.ok();
	}

	@PostMapping("/{documentId}/archive")
	public CommonResponse<Void> archive(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId) {
		documentService.archive(memberService.resolve(user), documentId);
		return CommonResponse.ok();
	}

	/** 보관 해제 */
	@DeleteMapping("/{documentId}/archive")
	public CommonResponse<Void> unarchive(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId) {
		documentService.unarchive(memberService.resolve(user), documentId);
		return CommonResponse.ok();
	}

	/** 버전 본문과 이 버전을 쓴 지원 */
	@GetMapping("/{documentId}/versions/{versionNo}")
	public CommonResponse<VersionDetailResVo> version(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId,
		@PathVariable int versionNo) {
		return CommonResponse.ok(documentService.version(memberService.resolve(user), documentId, versionNo));
	}

	/** 새 버전으로 저장 */
	@PostMapping("/{documentId}/versions")
	public CommonResponse<VersionNoResVo> addVersion(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId,
		@Valid @RequestBody VersionContentReqVo req) {
		int versionNo = documentService.addVersion(memberService.resolve(user), documentId, req.content());
		return CommonResponse.ok(new VersionNoResVo(versionNo));
	}

	/** 덮어쓰기. 최신이면서 아직 어느 지원에도 안 쓰인 버전만, 아니면 409 */
	@PutMapping("/{documentId}/versions/{versionNo}")
	public CommonResponse<Void> overwrite(
		@AuthenticationPrincipal AuthenticatedUser user,
		@PathVariable long documentId,
		@PathVariable int versionNo,
		@Valid @RequestBody VersionContentReqVo req) {
		documentService.overwrite(memberService.resolve(user), documentId, versionNo, req.content());
		return CommonResponse.ok();
	}

}
