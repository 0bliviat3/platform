package com.wan.jobflow.common.enums;

import com.wan.core.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

/**
 * JobFlow 업무 오류 코드. 입력 형식 오류(@Valid)나 로그인 오류는 core 의 CommonErrorCode 를 쓴다.
 * <p>없는 데이터와 남의 데이터는 똑같이 NOT_FOUND 로 응답한다. (그 ID 가 있다는 사실도 알려주지 않는다)
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum JobflowErrorCode implements ErrorCode {
	/** 공고가 없거나 남의 공고 */
	POSTING_NOT_FOUND(HttpStatus.NOT_FOUND, "공고를 찾을 수 없습니다."),
	/** 지원이 없거나 남의 지원 */
	APPLICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "지원 내역을 찾을 수 없습니다."),
	/** 전형 단계가 없거나 남의 단계 */
	STAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "전형 단계를 찾을 수 없습니다."),
	/** 문서(또는 버전)가 없거나 남의 문서 */
	DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다."),
	/** 같은 URL 의 공고가 이미 있음 */
	POSTING_URL_DUPLICATED(HttpStatus.CONFLICT, "이미 등록된 공고입니다."),
	/** 지원이 연결된 공고 삭제 */
	POSTING_HAS_APPLICATION(HttpStatus.CONFLICT, "지원 내역이 있는 공고는 삭제할 수 없습니다. 보관해 주세요."),
	/** 이미 지원한 공고에 또 지원 등록 */
	APPLICATION_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 지원한 공고입니다."),
	/** 최종 결과 단계가 있는데 단계 추가 */
	STAGE_FINAL_EXISTS(HttpStatus.CONFLICT, "최종 결과가 기록된 지원에는 단계를 추가할 수 없습니다."),
	/** 지원완료 단계 삭제 */
	STAGE_APPLIED_LOCKED(HttpStatus.CONFLICT, "지원완료 단계는 삭제할 수 없습니다."),
	/** 최종 결과가 아닌 단계에 포기 결과 */
	STAGE_WITHDRAWN_NOT_FINAL(HttpStatus.BAD_REQUEST, "포기는 최종 결과에서만 선택할 수 있습니다."),
	/** 지원에 쓰인 문서 삭제 */
	DOCUMENT_IN_USE(HttpStatus.CONFLICT, "지원에 사용한 문서는 삭제할 수 없습니다. 보관해 주세요."),
	/** 지원에 쓰였거나 최신이 아닌 버전 덮어쓰기 */
	DOCUMENT_VERSION_LOCKED(HttpStatus.CONFLICT, "이 버전은 수정할 수 없습니다. 새 버전으로 저장해 주세요."),
	/** 탈퇴 확인 글자가 다름 */
	WITHDRAW_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "확인 문구가 일치하지 않습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String code() {
		return name();
	}
}
