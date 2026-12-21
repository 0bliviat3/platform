package com.wan.jobflow.application.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.CommonErrorCode;
import com.wan.core.exception.ErrorCode;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.application.dto.req.ApplicationCreateReqVo;
import com.wan.jobflow.application.dto.req.ApplicationUpdateReqVo;
import com.wan.jobflow.application.dto.req.NewPostingReqVo;
import com.wan.jobflow.application.dto.res.ApplicationCountResVo;
import com.wan.jobflow.application.dto.res.ApplicationDetailResVo;
import com.wan.jobflow.application.dto.res.ApplicationListItemResVo;
import com.wan.jobflow.application.enums.ApplicationSort;
import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplicationStatusFilter;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.application.mapper.ApplicationSearch;
import com.wan.jobflow.application.mapper.StageMapper;
import com.wan.jobflow.application.mapper.StageParam;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.dto.res.PostingDetailResVo;
import com.wan.jobflow.posting.enums.PostingSort;
import com.wan.jobflow.posting.enums.PostingStatus;
import com.wan.jobflow.posting.enums.PostingStatusFilter;
import com.wan.jobflow.posting.service.PostingService;
import com.wan.jobflow.support.JobflowIntegrationTest;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 지원 서비스. 테스트마다 새 회원 둘(A, B)을 만든다.
 * <p>전형 단계는 StageService 가 아직 없어 StageMapper 로 직접 넣는다. (현재 상태 계산 SQL 확인용)
 */
@JobflowIntegrationTest
class ApplicationServiceTest {

	private static final LocalDate APPLIED_DATE = LocalDate.of(2026, 12, 1);

	@Autowired
	private ApplicationService applicationService;

	@Autowired
	private PostingService postingService;

	@Autowired
	private MemberService memberService;

	@Autowired
	private StageMapper stageMapper;

	private long memberA;
	private long memberB;

	@BeforeEach
	void setUp() {
		memberA = newMember();
		memberB = newMember();
	}

	@Test
	@DisplayName("기존 공고로 지원하면 지원완료 단계가 생기고 공고가 지원함이 된다")
	void createWithPosting() {
		long postingId = newPosting(memberA, "가나회사");
		long applicationId = applicationService.create(memberA, req(postingId, null));

		ApplicationDetailResVo detail = applicationService.detail(memberA, applicationId);
		assertThat(detail.postingId()).isEqualTo(postingId);
		assertThat(detail.status()).isEqualTo(ApplicationStatus.ACTIVE);
		assertThat(detail.stages()).singleElement().satisfies(s -> {
			assertThat(s.stageType()).isEqualTo(StageType.APPLIED);
			assertThat(s.result()).isEqualTo(StageResult.PENDING);
		});
		PostingDetailResVo posting = postingService.detail(memberA, postingId);
		assertThat(posting.status()).isEqualTo(PostingStatus.APPLIED);
		assertThat(posting.applicationId()).isEqualTo(applicationId);
		assertThat(postingService.list(memberA, null, PostingStatusFilter.ALL, PostingSort.LATEST, 1, 20)
			.counts().applied()).isEqualTo(1);
		assertThat(postingService.activities(memberA, postingId).getFirst()).satisfies(a -> {
			assertThat(a.targetType()).isEqualTo(ActivityTarget.APPLICATION);
			assertThat(a.action()).isEqualTo(ActivityAction.CREATED);
		});
	}

	@Test
	@DisplayName("공고 없이 지원하면 공고를 만들고 두 기록(공고 등록, 지원 등록)을 남긴다")
	void createWithNewPosting() {
		long applicationId = applicationService.create(memberA, req(null, new NewPostingReqVo(" 다라회사 ", "백엔드")));
		ApplicationDetailResVo detail = applicationService.detail(memberA, applicationId);
		assertThat(detail.companyName()).isEqualTo("다라회사");
		assertThat(detail.url()).isNull();
		assertThat(postingService.activities(memberA, detail.postingId()))
			.extracting(ActivityResVo::targetType)
			.containsExactlyInAnyOrder(ActivityTarget.POSTING, ActivityTarget.APPLICATION);
	}

	@Test
	@DisplayName("공고를 고르지 않거나 둘 다 보내면 400, 이미 지원한 공고면 409 다")
	void invalidCreate() {
		long postingId = newPosting(memberA, "가나회사");
		applicationService.create(memberA, req(postingId, null));

		assertError(() -> applicationService.create(memberA, req(null, null)), CommonErrorCode.INVALID_REQUEST);
		assertError(() -> applicationService.create(memberA, req(postingId, new NewPostingReqVo("가", "나"))),
			CommonErrorCode.INVALID_REQUEST);
		assertError(() -> applicationService.create(memberA, req(postingId, null)),
			JobflowErrorCode.APPLICATION_ALREADY_EXISTS);
	}

	@Test
	@DisplayName("남의 공고에 지원하거나 남의 지원을 보고, 고치고, 지우면 404 다")
	void ownership() {
		long postingId = newPosting(memberA, "가나회사");
		long applicationId = applicationService.create(memberA, req(postingId, null));

		assertError(() -> applicationService.create(memberB, req(postingId, null)), JobflowErrorCode.POSTING_NOT_FOUND);
		assertError(() -> applicationService.detail(memberB, applicationId), JobflowErrorCode.APPLICATION_NOT_FOUND);
		assertError(() -> applicationService.update(memberB, applicationId, update("메모")),
			JobflowErrorCode.APPLICATION_NOT_FOUND);
		assertError(() -> applicationService.delete(memberB, applicationId), JobflowErrorCode.APPLICATION_NOT_FOUND);

		assertThat(applicationService.detail(memberA, applicationId).memo()).isNull();
	}

	@Test
	@DisplayName("메모만 바꾸면 기록이 MEMO 하나이고, 바꾼 것이 없으면 기록이 생기지 않는다")
	void update() {
		long postingId = newPosting(memberA, "가나회사");
		long applicationId = applicationService.create(memberA, req(postingId, null));

		applicationService.update(memberA, applicationId, update("1차 면접 준비"));
		applicationService.update(memberA, applicationId, update("1차 면접 준비 "));

		assertThat(applicationService.detail(memberA, applicationId).memo()).isEqualTo("1차 면접 준비");
		assertThat(postingService.activities(memberA, postingId))
			.filteredOn(a -> a.action() == ActivityAction.UPDATED).singleElement()
			.satisfies(a -> assertThat(a.changedFields()).containsExactly("MEMO"));
	}

	@Test
	@DisplayName("지원이 있는 공고는 지울 수 없고, 지원을 지우면 지울 수 있다")
	void deletePostingWithApplication() {
		long postingId = newPosting(memberA, "가나회사");
		long applicationId = applicationService.create(memberA, req(postingId, null));
		addStage(memberA, applicationId, StageType.INTERVIEW, 2, StageResult.PENDING, LocalDate.now().plusDays(3));

		assertError(() -> postingService.delete(memberA, postingId), JobflowErrorCode.POSTING_HAS_APPLICATION);

		applicationService.delete(memberA, applicationId);
		assertError(() -> applicationService.detail(memberA, applicationId), JobflowErrorCode.APPLICATION_NOT_FOUND);
		assertThat(postingService.detail(memberA, postingId).status()).isEqualTo(PostingStatus.INTEREST);
		postingService.delete(memberA, postingId);
	}

	@Test
	@DisplayName("현재 상태와 탭 개수는 전형 단계에서 계산한다")
	void statusFromStages() {
		long active = applicationService.create(memberA, req(newPosting(memberA, "진행회사"), null));
		addStage(memberA, active, StageType.INTERVIEW, 2, StageResult.PENDING, LocalDate.now().plusDays(5));
		long failed = applicationService.create(memberA, req(newPosting(memberA, "탈락회사"), null));
		addStage(memberA, failed, StageType.DOCUMENT, 2, StageResult.FAIL, null);
		long passed = applicationService.create(memberA, req(newPosting(memberA, "합격회사"), null));
		addStage(memberA, passed, StageType.FINAL, 2, StageResult.PASS, null);
		long withdrawn = applicationService.create(memberA, req(newPosting(memberA, "포기회사"), null));
		addStage(memberA, withdrawn, StageType.FINAL, 2, StageResult.WITHDRAWN, null);
		applicationService.create(memberB, req(newPosting(memberB, "B회사"), null));

		PageResVo<ApplicationListItemResVo, ApplicationCountResVo> all =
			applicationService.list(memberA, null, ApplicationStatusFilter.ALL, ApplicationSort.NEXT_SCHEDULE, 1, 20);
		assertThat(all.total()).isEqualTo(4);
		assertThat(all.counts()).isEqualTo(new ApplicationCountResVo(4, 1, 1, 1, 1));
		assertThat(all.items().getFirst()).satisfies(item -> {
			assertThat(item.applicationId()).isEqualTo(active);
			assertThat(item.currentStageType()).isEqualTo(StageType.INTERVIEW);
			assertThat(item.nextScheduleDate()).isEqualTo(LocalDate.now().plusDays(5));
		});

		assertThat(applicationService.list(memberA, null, ApplicationStatusFilter.FAILED, ApplicationSort.LATEST, 1, 20)
			.items()).singleElement().satisfies(item -> assertThat(item.applicationId()).isEqualTo(failed));
		assertThat(applicationService.list(memberA, "합격", ApplicationStatusFilter.ALL, ApplicationSort.LATEST, 1, 20)
			.items()).singleElement().satisfies(item -> assertThat(item.status()).isEqualTo(ApplicationStatus.PASSED));
		assertThat(applicationService.detail(memberA, withdrawn).status()).isEqualTo(ApplicationStatus.WITHDRAWN);
	}

	@Test
	@DisplayName("같은 공고에 동시에 지원하면 하나만 성공하고 나머지는 이미 지원함(409)이다")
	void concurrentCreate() throws Exception {
		long postingId = newPosting(memberA, "가나회사");
		int threads = 8;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Object>> results = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				results.add(pool.submit(() -> {
					start.await();
					try {
						return applicationService.create(memberA, req(postingId, null));
					} catch (Exception e) {
						return e;
					}
				}));
			}
			start.countDown();

			List<Object> outcomes = new ArrayList<>();
			for (Future<Object> result : results) {
				outcomes.add(result.get());
			}
			assertThat(outcomes).filteredOn(Long.class::isInstance).hasSize(1);
			assertThat(outcomes).filteredOn(o -> !(o instanceof Long)).allSatisfy(o ->
				assertThat(o).isInstanceOfSatisfying(BusinessException.class,
					e -> assertThat(e.getErrorCode()).isEqualTo(JobflowErrorCode.APPLICATION_ALREADY_EXISTS)));
		} finally {
			pool.shutdownNow();
		}
	}

	private void addStage(long memberId, long applicationId, StageType type, int order, StageResult result,
						  LocalDate date) {
		StageParam param = new StageParam();
		param.setMemberId(memberId);
		param.setApplicationId(applicationId);
		param.setStageType(type);
		param.setSortOrder(order);
		param.setResult(result);
		param.setScheduledDate(date);
		param.setScheduledTime(date == null ? null : LocalTime.of(14, 0));
		stageMapper.insert(param);
	}

	private long newPosting(long memberId, String companyName) {
		return postingService.create(memberId,
			new PostingSaveReqVo(companyName, "백엔드", null, null, null, null, null, null));
	}

	private long newMember() {
		String id = "test-" + UUID.randomUUID();
		return memberService.resolve(new AuthenticatedUser(id, id + "@example.com", List.of()));
	}

	private static ApplicationCreateReqVo req(Long postingId, NewPostingReqVo newPosting) {
		return new ApplicationCreateReqVo(postingId, newPosting, APPLIED_DATE, ApplyChannel.JOB_SITE, null);
	}

	private static ApplicationUpdateReqVo update(String memo) {
		return new ApplicationUpdateReqVo(APPLIED_DATE, ApplyChannel.JOB_SITE, memo);
	}

	/** JobflowErrorCode 와 CommonErrorCode 를 모두 받도록 ErrorCode 로 받는다. */
	private static void assertError(ThrowableAssert.ThrowingCallable call, ErrorCode code) {
		assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,
			e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}
}
