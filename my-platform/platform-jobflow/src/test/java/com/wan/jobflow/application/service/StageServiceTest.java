package com.wan.jobflow.application.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.exception.CommonErrorCode;
import com.wan.core.exception.ErrorCode;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.enums.ActivityTarget;
import com.wan.jobflow.application.dto.req.ApplicationCreateReqVo;
import com.wan.jobflow.application.dto.req.StageCreateReqVo;
import com.wan.jobflow.application.dto.req.StageUpdateReqVo;
import com.wan.jobflow.application.dto.res.StageResVo;
import com.wan.jobflow.application.enums.ApplicationStatus;
import com.wan.jobflow.application.enums.ApplyChannel;
import com.wan.jobflow.application.enums.StageResult;
import com.wan.jobflow.application.enums.StageType;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 전형 단계 서비스. 테스트마다 새 회원 둘(A, B)과 A 의 지원 하나를 만든다. */
@JobflowIntegrationTest
class StageServiceTest {

	private static final LocalDate DAY = LocalDate.now().plusDays(7);

	@Autowired
	private StageService stageService;

	@Autowired
	private ApplicationService applicationService;

	@Autowired
	private PostingService postingService;

	@Autowired
	private MemberService memberService;

	private long memberA;
	private long memberB;
	private long postingId;
	private long applicationId;

	@BeforeEach
	void setUp() {
		memberA = newMember();
		memberB = newMember();
		postingId = postingService.create(memberA,
			new PostingSaveReqVo("가나회사", "백엔드", null, null, null, null, null, null));
		applicationId = applicationService.create(memberA,
			new ApplicationCreateReqVo(postingId, null, LocalDate.of(2026, 12, 1), ApplyChannel.JOB_SITE, null));
	}

	@Test
	@DisplayName("단계를 추가하면 다음 순서 번호를 받고, 결과를 비우면 대기 중이다")
	void create() {
		long document = stageService.create(memberA, applicationId, create(StageType.DOCUMENT, null));
		long interview = stageService.create(memberA, applicationId,
			new StageCreateReqVo(StageType.INTERVIEW, " 1차 면접 ", DAY, LocalTime.of(14, 0), "본사", null, null));

		List<StageResVo> stages = stages();
		assertThat(stages).extracting(StageResVo::stageId).containsExactly(stages.getFirst().stageId(), document, interview);
		assertThat(stages).extracting(StageResVo::sortOrder).containsExactly(1, 2, 3);
		assertThat(stages.getLast()).satisfies(s -> {
			assertThat(s.stageName()).isEqualTo("1차 면접");
			assertThat(s.result()).isEqualTo(StageResult.PENDING);
		});
		assertThat(postingService.activities(memberA, postingId).getFirst()).satisfies(a -> {
			assertThat(a.targetType()).isEqualTo(ActivityTarget.STAGE);
			assertThat(a.action()).isEqualTo(ActivityAction.CREATED);
		});
	}

	@Test
	@DisplayName("지원완료 추가, 시간만 입력, 최종이 아닌 포기는 400 이다")
	void invalidCreate() {
		assertError(() -> stageService.create(memberA, applicationId, create(StageType.APPLIED, null)),
			CommonErrorCode.INVALID_REQUEST);
		assertError(() -> stageService.create(memberA, applicationId,
				new StageCreateReqVo(StageType.INTERVIEW, null, null, LocalTime.of(10, 0), null, null, null)),
			CommonErrorCode.INVALID_REQUEST);
		assertError(() -> stageService.create(memberA, applicationId, create(StageType.INTERVIEW, StageResult.WITHDRAWN)),
			JobflowErrorCode.STAGE_WITHDRAWN_NOT_FINAL);
		assertThat(stages()).hasSize(1);
	}

	@Test
	@DisplayName("최종 단계가 있으면 더 추가할 수 없다")
	void finalExists() {
		stageService.create(memberA, applicationId, create(StageType.FINAL, StageResult.PASS));

		assertError(() -> stageService.create(memberA, applicationId, create(StageType.INTERVIEW, null)),
			JobflowErrorCode.STAGE_FINAL_EXISTS);
		assertThat(applicationService.detail(memberA, applicationId).status()).isEqualTo(ApplicationStatus.PASSED);
	}

	@Test
	@DisplayName("결과를 바꾸면 RESULT_SET, 다른 칸만 바꾸면 UPDATED, 바꾼 것이 없으면 기록하지 않는다")
	void update() {
		long stageId = stageService.create(memberA, applicationId, create(StageType.DOCUMENT, null));

		stageService.update(memberA, applicationId, stageId, update(null, StageResult.PASS));
		stageService.update(memberA, applicationId, stageId, update("서류 통과 ", StageResult.PASS));
		stageService.update(memberA, applicationId, stageId, update("서류 통과", StageResult.PASS));

		assertThat(stages().getLast().memo()).isEqualTo("서류 통과");
		List<ActivityResVo> records = postingService.activities(memberA, postingId).stream()
			.filter(a -> a.targetType() == ActivityTarget.STAGE && a.action() != ActivityAction.CREATED).toList();
		assertThat(records).extracting(ActivityResVo::action)
			.containsExactly(ActivityAction.UPDATED, ActivityAction.RESULT_SET);
		assertThat(records.getFirst().changedFields()).containsExactly("MEMO");
		assertThat(records.getLast().changedFields()).containsExactly("RESULT");

		assertError(() -> stageService.update(memberA, applicationId, stageId, update(null, StageResult.WITHDRAWN)),
			JobflowErrorCode.STAGE_WITHDRAWN_NOT_FINAL);
	}

	@Test
	@DisplayName("지원완료 단계는 지울 수 없고, 다른 단계는 지울 수 있다")
	void delete() {
		long appliedId = stages().getFirst().stageId();
		long stageId = stageService.create(memberA, applicationId, create(StageType.DOCUMENT, StageResult.FAIL));
		assertThat(applicationService.detail(memberA, applicationId).status()).isEqualTo(ApplicationStatus.FAILED);

		assertError(() -> stageService.delete(memberA, applicationId, appliedId), JobflowErrorCode.STAGE_APPLIED_LOCKED);
		stageService.delete(memberA, applicationId, stageId);

		assertThat(stages()).extracting(StageResVo::stageId).containsExactly(appliedId);
		assertThat(applicationService.detail(memberA, applicationId).status()).isEqualTo(ApplicationStatus.ACTIVE);
	}

	@Test
	@DisplayName("남의 지원이나 다른 지원의 단계는 404 다")
	void ownership() {
		long stageId = stageService.create(memberA, applicationId, create(StageType.DOCUMENT, null));
		long otherPosting = postingService.create(memberA,
			new PostingSaveReqVo("다라회사", "백엔드", null, null, null, null, null, null));
		long otherApplication = applicationService.create(memberA,
			new ApplicationCreateReqVo(otherPosting, null, LocalDate.of(2026, 12, 1), null, null));

		assertError(() -> stageService.create(memberB, applicationId, create(StageType.DOCUMENT, null)),
			JobflowErrorCode.APPLICATION_NOT_FOUND);
		assertError(() -> stageService.update(memberB, applicationId, stageId, update("x", null)),
			JobflowErrorCode.APPLICATION_NOT_FOUND);
		assertError(() -> stageService.delete(memberA, otherApplication, stageId), JobflowErrorCode.STAGE_NOT_FOUND);
		assertThat(stages()).hasSize(2);
	}

	@Test
	@DisplayName("같은 지원에 동시에 단계를 추가해도 순서 번호가 겹치지 않고, 최종은 하나만 들어간다")
	void concurrentCreate() throws Exception {
		List<Object> interviews = runConcurrently(8, () -> stageService.create(memberA, applicationId,
			create(StageType.INTERVIEW, null)));
		assertThat(interviews).allMatch(Long.class::isInstance);
		assertThat(stages()).extracting(StageResVo::sortOrder).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);

		List<Object> finals = runConcurrently(8, () -> stageService.create(memberA, applicationId,
			create(StageType.FINAL, StageResult.PASS)));
		assertThat(finals).filteredOn(Long.class::isInstance).hasSize(1);
		assertThat(finals).filteredOn(o -> !(o instanceof Long)).allSatisfy(o ->
			assertThat(o).isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(JobflowErrorCode.STAGE_FINAL_EXISTS)));
	}

	private static List<Object> runConcurrently(int threads, Callable<Long> task) throws Exception {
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
			List<Object> outcomes = new ArrayList<>();
			for (Future<Object> f : futures) {
				outcomes.add(f.get());
			}
			return outcomes;
		} finally {
			pool.shutdownNow();
		}
	}

	private List<StageResVo> stages() {
		return applicationService.detail(memberA, applicationId).stages();
	}

	private static StageCreateReqVo create(StageType type, StageResult result) {
		return new StageCreateReqVo(type, null, null, null, null, result, null);
	}

	private static StageUpdateReqVo update(String memo, StageResult result) {
		return new StageUpdateReqVo(null, null, null, null, result, memo);
	}

	private long newMember() {
		String id = "test-" + UUID.randomUUID();
		return memberService.resolve(new AuthenticatedUser(id, id + "@example.com", List.of()));
	}

	private static void assertError(ThrowableAssert.ThrowingCallable call, ErrorCode code) {
		assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,
			e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}

}
