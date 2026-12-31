package com.wan.jobflow.document.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.ErrorCode;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.application.dto.req.ApplicationCreateReqVo;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.service.ApplicationService;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.document.dto.req.DocumentCreateReqVo;
import com.wan.jobflow.document.dto.res.DocumentDetailResVo;
import com.wan.jobflow.document.dto.res.DocumentListItemResVo;
import com.wan.jobflow.document.dto.res.DocumentListResVo;
import com.wan.jobflow.document.dto.res.VersionDetailResVo;
import com.wan.jobflow.document.dto.res.VersionListItemResVo;
import com.wan.jobflow.document.dto.res.VersionUsageResVo;
import com.wan.jobflow.document.enums.DocType;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.service.PostingService;
import com.wan.jobflow.support.JobflowIntegrationTest;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** 문서 서비스. 테스트마다 새 회원 둘(A, B)과 A 의 이력서 하나(v1)를 만든다. */
@JobflowIntegrationTest
public class DocumentServiceTest {

	@Autowired
	private DocumentService documentService;

	@Autowired
	private ApplicationService applicationService;

	@Autowired
	private PostingService postingService;

	@Autowired
	private MemberService memberService;

	/** 지원에 버전을 연결하는 기능(1.8.4) 전이라 연결 행은 직접 넣는다. */
	@Autowired
	private JdbcTemplate jdbcTemplate;

	private long memberA;
	private long memberB;
	private long documentId;

	@BeforeEach
	void setUp() {
		memberA = newMember();
		memberB = newMember();
		documentId = documentService.create(memberA, new DocumentCreateReqVo(DocType.RESUME, " 백엔드 이력서 ", "본문 v1"));
	}

	@Test
	@DisplayName("문서를 등록하면 v1 이 함께 생기고, 이름은 앞뒤 공백을 뺀다")
	void create() {
		DocumentDetailResVo detail = documentService.detail(memberA, documentId);
		assertThat(detail.title()).isEqualTo("백엔드 이력서");
		assertThat(detail.docType()).isEqualTo(DocType.RESUME);
		assertThat(detail.archived()).isFalse();
		assertThat(detail.versions()).extracting(VersionListItemResVo::versionNo).containsExactly(1);
		assertThat(detail.versions().getFirst().editable()).isTrue();

		VersionDetailResVo v1 = documentService.version(memberA, documentId, 1);
		assertThat(v1.content()).isEqualTo("본문 v1");
		assertThat(v1.latest()).isTrue();
		assertThat(v1.applications()).isEmpty();
		assertThat(activities()).containsExactly("CREATED:null");
	}

	@Test
	@DisplayName("남의 문서는 조회, 수정, 버전, 보관, 삭제 모두 없는 문서와 같은 404 다")
	void otherMember() {
		JobflowErrorCode notFound = JobflowErrorCode.DOCUMENT_NOT_FOUND;
		assertError(() -> documentService.detail(memberB, documentId), notFound);
		assertError(() -> documentService.version(memberB, documentId, 1), notFound);
		assertError(() -> documentService.rename(memberB, documentId, "남의 이름"), notFound);
		assertError(() -> documentService.addVersion(memberB, documentId, "남의 본문"), notFound);
		assertError(() -> documentService.overwrite(memberB, documentId, 1, "남의 본문"), notFound);
		assertError(() -> documentService.archive(memberB, documentId), notFound);
		assertError(() -> documentService.unarchive(memberB, documentId), notFound);
		assertError(() -> documentService.delete(memberB, documentId), notFound);

		assertThat(documentService.list(memberB, null, false).items()).isEmpty();
		assertThat(documentService.version(memberA, documentId, 1).content()).isEqualTo("본문 v1");
		assertThat(documentService.detail(memberA, documentId).versions()).hasSize(1);
	}

	@Test
	@DisplayName("없는 버전 번호는 404 다")
	void versionNotFound() {
		assertError(() -> documentService.version(memberA, documentId, 2), JobflowErrorCode.DOCUMENT_NOT_FOUND);
		assertError(() -> documentService.overwrite(memberA, documentId, 2, "본문"), JobflowErrorCode.DOCUMENT_NOT_FOUND);
	}

	@Test
	@DisplayName("목록은 종류로 거르고, 탭 개수는 종류와 상관없이 센다. 최근에 고친 문서가 위로 온다")
	void list() {
		long coverLetter = documentService.create(memberA, new DocumentCreateReqVo(DocType.COVER_LETTER, "자기소개서", "본문"));
		// UPDATED_AT 은 초 단위라 같은 초에 만든 두 문서는 순서를 가릴 수 없다. 지금까지의 버전을 하루 전으로 돌린다.
		jdbcTemplate.update("UPDATE DOCUMENT_VERSION SET UPDATED_AT = NOW() - INTERVAL 1 DAY WHERE MEMBER_ID = ?", memberA);
		documentService.addVersion(memberA, documentId, "본문 v2");

		DocumentListResVo all = documentService.list(memberA, null, false);
		assertThat(all.items()).extracting(DocumentListItemResVo::documentId).containsExactly(documentId, coverLetter);
		assertThat(all.items().getFirst().latestVersionNo()).isEqualTo(2);
		assertThat(all.counts().all()).isEqualTo(2);
		assertThat(all.counts().resume()).isEqualTo(1);
		assertThat(all.counts().coverLetter()).isEqualTo(1);

		DocumentListResVo resumes = documentService.list(memberA, DocType.RESUME, false);
		assertThat(resumes.items()).extracting(DocumentListItemResVo::documentId).containsExactly(documentId);
		assertThat(resumes.counts().all()).isEqualTo(2);
	}

	@Test
	@DisplayName("같은 이름으로 바꾸면 기록이 남지 않는다")
	void rename() {
		documentService.rename(memberA, documentId, "프론트 이력서");
		documentService.rename(memberA, documentId, " 프론트 이력서 ");

		assertThat(documentService.detail(memberA, documentId).title()).isEqualTo("프론트 이력서");
		assertThat(activities()).containsExactly("CREATED:null", "UPDATED:TITLE");
	}

	@Test
	@DisplayName("새 버전을 저장하면 번호가 하나씩 오르고, 최신 버전만 덮어쓸 수 있다")
	void addVersionAndOverwrite() {
		documentService.overwrite(memberA, documentId, 1, "본문 v1 고침");
		documentService.overwrite(memberA, documentId, 1, "본문 v1 고침"); // 같은 본문. 기록 없음
		assertThat(documentService.addVersion(memberA, documentId, "본문 v2")).isEqualTo(2);

		assertError(() -> documentService.overwrite(memberA, documentId, 1, "옛 버전 고침"),
			JobflowErrorCode.DOCUMENT_VERSION_LOCKED);
		assertThat(documentService.version(memberA, documentId, 1).content()).isEqualTo("본문 v1 고침");
		assertThat(documentService.version(memberA, documentId, 1).editable()).isFalse();
		assertThat(documentService.detail(memberA, documentId).versions())
			.extracting(VersionListItemResVo::versionNo, VersionListItemResVo::editable)
			.containsExactly(tuple(2, true), tuple(1, false));
		assertThat(activities()).containsExactly("CREATED:null", "UPDATED:CONTENT", "UPDATED:VERSION_NO");
	}

	@Test
	@DisplayName("지원에 쓰인 버전은 최신이어도 덮어쓸 수 없고, 그 버전을 쓴 지원이 보인다")
	void usedVersionIsReadOnly() {
		long applicationId = newApplication("가나회사", "백엔드");
		link(applicationId, 1);

		assertError(() -> documentService.overwrite(memberA, documentId, 1, "고침"),
			JobflowErrorCode.DOCUMENT_VERSION_LOCKED);

		VersionDetailResVo v1 = documentService.version(memberA, documentId, 1);
		assertThat(v1.content()).isEqualTo("본문 v1");
		assertThat(v1.latest()).isTrue();
		assertThat(v1.editable()).isFalse();
		assertThat(v1.applications()).extracting(VersionUsageResVo::applicationId, VersionUsageResVo::companyName)
			.containsExactly(tuple(applicationId, "가나회사"));

		// 새 버전은 언제든 만들 수 있고, 새 버전은 덮어쓸 수 있다.
		assertThat(documentService.addVersion(memberA, documentId, "본문 v2")).isEqualTo(2);
		documentService.overwrite(memberA, documentId, 2, "본문 v2 고침");
		assertThat(documentService.list(memberA, null, false).items().getFirst().usedCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("지원에 쓰인 문서는 지울 수 없고 보관한다. 보관은 한 번만 기록하고, 해제하면 목록으로 돌아온다")
	void deleteInUseAndArchive() {
		link(newApplication("가나회사", "백엔드"), 1);
		assertError(() -> documentService.delete(memberA, documentId), JobflowErrorCode.DOCUMENT_IN_USE);

		documentService.archive(memberA, documentId);
		documentService.archive(memberA, documentId);
		assertThat(documentService.detail(memberA, documentId).archived()).isTrue();
		assertThat(documentService.list(memberA, null, false).items()).isEmpty();
		assertThat(documentService.list(memberA, null, true).items())
			.extracting(DocumentListItemResVo::documentId).containsExactly(documentId);
		assertThat(documentService.list(memberA, null, true).counts().resume()).isEqualTo(1);

		documentService.unarchive(memberA, documentId);
		documentService.unarchive(memberA, documentId);
		assertThat(documentService.list(memberA, null, false).items()).hasSize(1);
		assertThat(activities()).containsExactly("CREATED:null", "ARCHIVED:null", "UPDATED:ARCHIVED_AT");
	}

	@Test
	@DisplayName("쓰이지 않은 문서는 버전과 함께 지워지고, 삭제 기록은 남는다")
	void delete() {
		documentService.addVersion(memberA, documentId, "본문 v2");
		documentService.delete(memberA, documentId);

		assertError(() -> documentService.detail(memberA, documentId), JobflowErrorCode.DOCUMENT_NOT_FOUND);
		assertThat(jdbcTemplate.queryForObject(
			"SELECT COUNT(*) FROM DOCUMENT_VERSION WHERE DOCUMENT_ID = ?", Long.class, documentId)).isZero();
		assertThat(activities()).containsExactly("CREATED:null", "UPDATED:VERSION_NO", "DELETED:null");
	}

	@Test
	@DisplayName("같은 문서에 동시에 새 버전을 저장해도 번호가 겹치지 않는다")
	void concurrentAddVersion() throws Exception {
		List<Object> results = runConcurrently(8, () -> documentService.addVersion(memberA, documentId, "동시 저장"));

		assertThat(results).containsExactlyInAnyOrder(2, 3, 4, 5, 6, 7, 8, 9);
		assertThat(documentService.detail(memberA, documentId).versions())
			.extracting(VersionListItemResVo::versionNo).containsExactly(9, 8, 7, 6, 5, 4, 3, 2, 1);
	}

	private long newMember() {
		String id = "test-" + UUID.randomUUID();
		return memberService.resolve(new AuthenticatedUser(id, id + "@example.com", List.of()));
	}

	private long newApplication(String companyName, String jobTitle) {
		long postingId = postingService.create(memberA,
			new PostingSaveReqVo(companyName, jobTitle, null, null, null, null, null, null));
		return applicationService.create(memberA,
			new ApplicationCreateReqVo(postingId, null, LocalDate.of(2026, 12, 1), ApplyChannel.JOB_SITE, null));
	}

	/** A 의 지원에 이 문서의 버전을 연결한다. (1.8.4 에서 ApplicationService 가 대신한다) */
	private void link(long applicationId, int versionNo) {
		long versionId = documentService.version(memberA, documentId, versionNo).versionId();
		jdbcTemplate.update("INSERT INTO APPLICATION_DOCUMENT (APPLICATION_ID, VERSION_ID, MEMBER_ID) VALUES (?, ?, ?)",
			applicationId, versionId, memberA);
	}

	/** 이 문서의 기록을 "ACTION:CHANGED_FIELDS" 로, 오래된 것부터 */
	private List<String> activities() {
		return jdbcTemplate.queryForList("""
                                SELECT ACTION, CHANGED_FIELDS
                                FROM ACTIVITY
                                WHERE MEMBER_ID = ? AND TARGET_TYPE = 'DOCUMENT' AND TARGET_ID = ?
                                ORDER BY ACTIVITY_ID""", memberA, documentId).stream()
			.map((Map<String, Object> row) -> row.get("ACTION") + ":" + row.get("CHANGED_FIELDS"))
			.toList();
	}

	private static List<Object> runConcurrently(int threads, Callable<Integer> task) throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Object>> futures = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				futures.add(pool.submit(() -> {
					start.await();
					try {
						return task.call();
					} catch (Exception e) {
						return e;
					}
				}));
			}
			start.countDown();
			List<Object> results = new ArrayList<>();
			for (Future<Object> future : futures) {
				results.add(future.get(30, TimeUnit.SECONDS));
			}
			return results;
		} finally {
			pool.shutdownNow();
		}
	}

	private static void assertError(ThrowableAssert.ThrowingCallable call, ErrorCode code) {
		assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,
			e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}

}
