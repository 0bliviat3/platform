package com.wan.jobflow.document.service;

import com.wan.core.exception.BusinessException;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.activity.service.ActivityService;
import com.wan.jobflow.activity.service.ChangedFields;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.document.dto.req.DocumentCreateReqVo;
import com.wan.jobflow.document.dto.res.DocumentCountResVo;
import com.wan.jobflow.document.dto.res.DocumentDetailResVo;
import com.wan.jobflow.document.dto.res.DocumentListItemResVo;
import com.wan.jobflow.document.dto.res.DocumentListResVo;
import com.wan.jobflow.document.dto.res.VersionDetailResVo;
import com.wan.jobflow.document.dto.res.VersionListItemResVo;
import com.wan.jobflow.document.dto.res.VersionUsageResVo;
import com.wan.jobflow.document.enums.DocType;
import com.wan.jobflow.document.mapper.DocumentMapper;
import com.wan.jobflow.document.mapper.DocumentParam;
import com.wan.jobflow.document.mapper.DocumentRow;
import com.wan.jobflow.document.mapper.DocumentSearch;
import com.wan.jobflow.document.mapper.DocumentVersionMapper;
import com.wan.jobflow.document.mapper.VersionListRow;
import com.wan.jobflow.document.mapper.VersionParam;
import com.wan.jobflow.document.mapper.VersionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 문서 (S40, S41). 모든 메소드는 컨트롤러가 MemberService.resolve 로 얻은 memberId 를 받는다.
 * <p>남의 문서는 없는 문서와 똑같이 DOCUMENT_NOT_FOUND (404) 로 답한다.
 * <p>본문(content)은 가장 민감한 값이다. 예외 메시지, 로그, 기록(ACTIVITY)에 넣지 않는다.
 */
@Service
@RequiredArgsConstructor
public class DocumentService {

	private final DocumentMapper documentMapper;
	private final DocumentVersionMapper versionMapper;
	private final ActivityService activityService;

	/** @param docType null 이면 전체 */
	@Transactional(readOnly = true)
	public DocumentListResVo list(long memberId, DocType docType, boolean archived) {
		List<DocumentListItemResVo> items = documentMapper.findList(new DocumentSearch(memberId, docType, archived))
			.stream().map(DocumentListItemResVo::from).toList();
		DocumentCountResVo counts = DocumentCountResVo.from(documentMapper.countByType(memberId, archived));
		return new DocumentListResVo(items, counts);
	}

	@Transactional(readOnly = true)
	public DocumentDetailResVo detail(long memberId, long documentId) {
		DocumentRow row = getOwned(memberId, documentId);
		List<VersionListRow> versions = versionMapper.findByDocumentId(memberId, documentId);
		int latestVersionNo = versions.isEmpty() ? 0 : versions.getFirst().versionNo(); // 최신부터 온다
		return DocumentDetailResVo.from(row, versions.stream()
			.map(version -> VersionListItemResVo.from(version, latestVersionNo)).toList());
	}

	/** 문서와 v1 을 함께 만든다. @return 새 문서 ID */
	@Transactional
	public long create(long memberId, DocumentCreateReqVo req) {
		DocumentParam param = new DocumentParam();
		param.setMemberId(memberId);
		param.setDocType(req.docType());
		param.setTitle(req.title().strip());
		documentMapper.insert(param);

		insertVersion(memberId, param.getDocumentId(), 1, req.content());
		activityService.record(memberId, ActivityTarget.DOCUMENT, param.getDocumentId(), null, ActivityAction.CREATED, null);
		return param.getDocumentId();
	}

	/** 이름 변경. 같은 이름이면 쓰기와 기록 없이 끝낸다. */
	@Transactional
	public void rename(long memberId, long documentId, String title) {
		DocumentRow before = getOwned(memberId, documentId);
		String after = title.strip();
		ChangedFields changed = new ChangedFields().compare("TITLE", before.title(), after);
		if (changed.isEmpty()) {
			return;
		}
		documentMapper.updateTitle(memberId, documentId, after);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.UPDATED, changed);
	}

	/** 새 버전으로 저장. 어느 버전이든 언제든 새 버전은 만들 수 있다. @return 새 버전 번호 */
	@Transactional
	public int addVersion(long memberId, long documentId, String content) {
		lockOwned(memberId, documentId);
		int versionNo = versionMapper.nextVersionNo(memberId, documentId);
		insertVersion(memberId, documentId, versionNo, content);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.UPDATED,
			new ChangedFields().compare("VERSION_NO", versionNo - 1, versionNo));
		return versionNo;
	}

	/**
	 * 덮어쓰기. 최신이면서 아직 어느 지원에도 쓰이지 않은 버전만 된다. (기획서 "문서 버전")
	 * 같은 본문이면 쓰기와 기록 없이 끝낸다.
	 */
	@Transactional
	public void overwrite(long memberId, long documentId, int versionNo, String content) {
		lockOwned(memberId, documentId);
		VersionRow version = getVersion(memberId, documentId, versionNo);
		int latestVersionNo = versionMapper.nextVersionNo(memberId, documentId) - 1;
		if (versionNo != latestVersionNo || versionMapper.isUsed(memberId, version.versionId())) {
			throw new BusinessException(JobflowErrorCode.DOCUMENT_VERSION_LOCKED);
		}
		ChangedFields changed = new ChangedFields().compare("CONTENT", version.content(), content);
		if (changed.isEmpty()) {
			return;
		}
		versionMapper.updateContent(memberId, documentId, versionNo, content);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.UPDATED, changed);
	}

	/** 버전 하나와 이 버전을 쓴 지원. 본문을 내려주는 유일한 메소드다. */
	@Transactional(readOnly = true)
	public VersionDetailResVo version(long memberId, long documentId, int versionNo) {
		VersionRow version = getVersion(memberId, documentId, versionNo);
		int latestVersionNo = versionMapper.nextVersionNo(memberId, documentId) - 1;
		List<VersionUsageResVo> applications = versionMapper.findApplications(memberId, version.versionId())
			.stream().map(VersionUsageResVo::from).toList();
		return VersionDetailResVo.from(version, latestVersionNo, applications);
	}

	/** 보관. 이미 보관한 문서면 아무것도 하지 않는다 (기록도 한 번만). */
	@Transactional
	public void archive(long memberId, long documentId) {
		if (getOwned(memberId, documentId).archivedAt() != null) {
			return;
		}
		documentMapper.archive(memberId, documentId);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.ARCHIVED, null);
	}

	/** 보관 해제. 보관하지 않은 문서면 아무것도 하지 않는다. */
	@Transactional
	public void unarchive(long memberId, long documentId) {
		DocumentRow before = getOwned(memberId, documentId);
		if (before.archivedAt() == null) {
			return;
		}
		documentMapper.unarchive(memberId, documentId);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.UPDATED,
			new ChangedFields().compare("ARCHIVED_AT", before.archivedAt(), null));
	}

	/** 삭제. 지원에 쓰인 버전이 하나라도 있으면 409 → 화면이 보관을 안내한다. */
	@Transactional
	public void delete(long memberId, long documentId) {
		lockOwned(memberId, documentId);
		if (documentMapper.existsUsedVersion(memberId, documentId)) {
			throw new BusinessException(JobflowErrorCode.DOCUMENT_IN_USE);
		}
		try {
			versionMapper.deleteByDocumentId(memberId, documentId);
		} catch (DataIntegrityViolationException e) {
			// 확인과 삭제 사이에 다른 요청이 버전을 지원에 연결한 경우. FK RESTRICT 가 막는다.
			throw new BusinessException(JobflowErrorCode.DOCUMENT_IN_USE);
		}
		documentMapper.delete(memberId, documentId);
		activityService.record(memberId, ActivityTarget.DOCUMENT, documentId, null, ActivityAction.DELETED, null);
	}

	private DocumentRow getOwned(long memberId, long documentId) {
		DocumentRow row = documentMapper.findById(memberId, documentId);
		if (row == null) {
			throw new BusinessException(JobflowErrorCode.DOCUMENT_NOT_FOUND);
		}
		return row;
	}

	/** 문서 행을 잠근다. 남의 문서면 잠그지 않고 404. 같은 문서의 버전 작업은 이 잠금으로 차례가 된다. */
	private void lockOwned(long memberId, long documentId) {
		if (documentMapper.lockById(memberId, documentId) == null) {
			throw new BusinessException(JobflowErrorCode.DOCUMENT_NOT_FOUND);
		}
	}

	/** 버전이 없으면 문서가 없는 것과 같은 404. (주소의 버전 번호가 틀린 경우) */
	private VersionRow getVersion(long memberId, long documentId, int versionNo) {
		VersionRow version = versionMapper.findByNo(memberId, documentId, versionNo);
		if (version == null) {
			throw new BusinessException(JobflowErrorCode.DOCUMENT_NOT_FOUND);
		}
		return version;
	}

	private void insertVersion(long memberId, long documentId, int versionNo, String content) {
		VersionParam param = new VersionParam();
		param.setMemberId(memberId);
		param.setDocumentId(documentId);
		param.setVersionNo(versionNo);
		param.setContent(content);
		versionMapper.insert(param);
	}

}
