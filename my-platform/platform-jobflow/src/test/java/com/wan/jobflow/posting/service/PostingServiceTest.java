package com.wan.jobflow.posting.service;

import com.wan.core.exception.BusinessException;
import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.activity.dto.res.ActivityResVo;
import com.wan.jobflow.activity.enums.ActivityAction;
import com.wan.jobflow.activity.mapper.ActivityMapper;
import com.wan.jobflow.common.dto.PageResVo;
import com.wan.jobflow.common.enums.JobflowErrorCode;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.posting.dto.req.PostingSaveReqVo;
import com.wan.jobflow.posting.dto.res.PostingCountResVo;
import com.wan.jobflow.posting.dto.res.PostingListItemResVo;
import com.wan.jobflow.posting.enums.EmploymentType;
import com.wan.jobflow.posting.enums.PostingSort;
import com.wan.jobflow.posting.enums.PostingSource;
import com.wan.jobflow.posting.enums.PostingStatus;
import com.wan.jobflow.posting.enums.PostingStatusFilter;
import com.wan.jobflow.support.JobflowIntegrationTest;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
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
 * 공고 서비스. 테스트마다 새 회원 둘(A, B)을 만들어 다른 테스트의 데이터와 섞이지 않게 한다.
 * <p>입력 검사(@Valid, URL 형식)는 컨트롤러를 거쳐야 동작하므로 컨트롤러 테스트에서 확인한다.
 */
@JobflowIntegrationTest
class PostingServiceTest {

	private static final String URL = "https://example.com/jobs/1";

	@Autowired
	private PostingService postingService;

	@Autowired
	private MemberService memberService;

	@Autowired
	private ActivityMapper activityMapper;

	private long memberA;
	private long memberB;

	@BeforeEach
	void setUp() {
		memberA = newMember();
		memberB = newMember();
	}

	@Test
	@DisplayName("남의 공고는 상세, 수정, 보관, 삭제, 기록 조회가 모두 404다")
	void otherMembersPostingIsNotFound() {
		long postingId = postingService.create(memberA, req("가나회사", URL));

		assertError(() -> postingService.detail(memberB, postingId), JobflowErrorCode.POSTING_NOT_FOUND);
		assertError(() -> postingService.update(memberB, postingId, req("바꾼회사", null)),
			JobflowErrorCode.POSTING_NOT_FOUND);

		assertError(() -> postingService.archive(memberB, postingId), JobflowErrorCode.POSTING_NOT_FOUND);
		assertError(() -> postingService.delete(memberB, postingId), JobflowErrorCode.POSTING_NOT_FOUND);
		assertError(() -> postingService.activities(memberB, postingId), JobflowErrorCode.POSTING_NOT_FOUND);
		assertThat(postingService.checkUrl(memberB, URL).exists()).isFalse();

		// A 의 공고는 그대로다.
		assertThat(postingService.detail(memberA, postingId).companyName()).isEqualTo("가나회사");
	}

	@Test
	@DisplayName("같은 URL은 앞뒤 공백이 달라도 중복이다. URL이 없는 공고와 다른 회원의 같은 URL은 등록된다")
	void duplicateUrl() {
		long postingId = postingService.create(memberA, req("가나회사", URL));

		assertError(() -> postingService.create(memberA, req("다라회사", "  " + URL + " ")),
			JobflowErrorCode.POSTING_URL_DUPLICATED);
		assertThat(postingService.checkUrl(memberA, " " + URL).postingId()).isEqualTo(postingId);

		postingService.create(memberA, req("마바회사", null));
		postingService.create(memberA, req("사아회사", "")); // 화면은 빈 입력을 "" 로 보낸다
		postingService.create(memberB, req("가나회사", URL));
	}

	@Test
	@DisplayName("다른 공고가 쓰는 URL 로 수정하면 중복이다")
	void updateToDuplicateUrl() {
		postingService.create(memberA, req("가나회사", URL));
		long otherId = postingService.create(memberA, req("다라회사", null));

		assertError(() -> postingService.update(memberA, otherId, req("다라회사", URL)),
			JobflowErrorCode.POSTING_URL_DUPLICATED);
	}

	@Test
	@DisplayName("수정하면 바뀐 컬럼 이름만 기록하고, 바뀐 것이 없으면 기록하지 않는다")
	void updateRecordsChangedFields() {
		long postingId = postingService.create(memberA, req("가나회사", URL, null, "처음 메모"));

		postingService.update(memberA, postingId, req("가나회사", URL, null, "바꾼 메모"));
		postingService.update(memberA, postingId, req(" 가나회사 ", URL, null, "바꾼 메모")); // 공백만 다름

		List<ActivityResVo> activities = postingService.activities(memberA, postingId);
		assertThat(activities).extracting(ActivityResVo::action)
			.containsExactly(ActivityAction.UPDATED, ActivityAction.CREATED);
		assertThat(activities.getFirst().changedFields()).containsExactly("MEMO");
		assertThat(postingService.detail(memberA, postingId).memo()).isEqualTo("바꾼 메모");
	}

	@Test
	@DisplayName("보관한 공고는 목록에서 빠지고, 두 번 보관해도 기록은 한 번이다")
	void archive() {
		long postingId = postingService.create(memberA, req("가나회사", URL));

		postingService.archive(memberA, postingId);
		postingService.archive(memberA, postingId);

		var page = list(null, PostingStatusFilter.ALL, PostingSort.LATEST);
		assertThat(page.total()).isZero();
		assertThat(page.counts().all()).isZero();
		assertThat(postingService.detail(memberA, postingId).archived()).isTrue();
		assertThat(postingService.activities(memberA, postingId)).extracting(ActivityResVo::action)
			.containsExactly(ActivityAction.ARCHIVED, ActivityAction.CREATED);
		// 보관해도 URL 중복 확인에는 걸린다 (유일키는 보관한 공고에도 있다)
		assertThat(postingService.checkUrl(memberA, URL).exists()).isTrue();
	}

	@Test
	@DisplayName("삭제하면 공고와 그 공고의 기록이 같이 지워진다")
	void delete() {
		long postingId = postingService.create(memberA, req("가나회사", URL));
		postingService.update(memberA, postingId, req("바꾼회사", URL));

		postingService.delete(memberA, postingId);

		assertError(() -> postingService.detail(memberA, postingId), JobflowErrorCode.POSTING_NOT_FOUND);
		assertThat(activityMapper.findByPosting(memberA, postingId, 20)).isEmpty();
		// 지운 공고의 URL 은 다시 등록할 수 있다
		postingService.create(memberA, req("가나회사", URL));
	}

	@Test
	@DisplayName("마감일이 지난 공고는 마감 탭, 상시와 마감 전 공고는 관심 탭이다. 마감일 순에서 상시는 맨 뒤다")
	void statusAndSort() {
		LocalDate today = LocalDate.now();
		postingService.create(memberA, req("상시회사", null, null, null));
		postingService.create(memberA, req("지난회사", null, today.minusDays(1), null));
		postingService.create(memberA, req("오늘회사", null, today, null));

		var all = list(null, PostingStatusFilter.ALL, PostingSort.DEADLINE);
		assertThat(all.items()).extracting(PostingListItemResVo::companyName)
			.containsExactly("지난회사", "오늘회사", "상시회사");
		assertThat(all.items()).extracting(PostingListItemResVo::status)
			.containsExactly(PostingStatus.CLOSED, PostingStatus.INTEREST, PostingStatus.INTEREST);
		assertThat(all.counts().all()).isEqualTo(3);
		assertThat(all.counts().interest()).isEqualTo(2);
		assertThat(all.counts().closed()).isEqualTo(1);

		assertThat(list(null, PostingStatusFilter.CLOSED, PostingSort.LATEST).items())
			.extracting(PostingListItemResVo::companyName).containsExactly("지난회사");
		assertThat(list(null, PostingStatusFilter.INTEREST, PostingSort.LATEST).total()).isEqualTo(2);
	}

	@Test
	@DisplayName("검색어의 _ 와 % 는 글자 그대로 찾는다")
	void searchEscapesWildcards() {
		postingService.create(memberA, req("가나_회사", null));
		postingService.create(memberA, req("가나1회사", null));
		postingService.create(memberA, req("100%회사", null));
		postingService.create(memberA, req("100회사", null));

		assertThat(list("_", PostingStatusFilter.ALL, PostingSort.LATEST).items())
			.extracting(PostingListItemResVo::companyName).containsExactly("가나_회사");
		assertThat(list("%", PostingStatusFilter.ALL, PostingSort.LATEST).items())
			.extracting(PostingListItemResVo::companyName).containsExactly("100%회사");
		// 탭 개수도 검색어를 따른다
		assertThat(list("_", PostingStatusFilter.ALL, PostingSort.LATEST).counts().all()).isEqualTo(1);
	}

	@Test
	@DisplayName("같은 URL 을 동시에 등록하면 하나만 성공하고 나머지는 중복 오류다")
	void concurrentCreateWithSameUrl() throws Exception {
		int threads = 8;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Object>> results = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				results.add(pool.submit(() -> {
					start.await();
					try {
						return postingService.create(memberA, req("가나회사", URL));
					} catch (Exception e) {
						return e; // 어떤 예외였는지 아래에서 확인한다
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
					e -> assertThat(e.getErrorCode()).isEqualTo(JobflowErrorCode.POSTING_URL_DUPLICATED)));
		} finally {
			pool.shutdownNow();
		}
	}

	private PageResVo<PostingListItemResVo, PostingCountResVo> list(
		String q, PostingStatusFilter status, PostingSort sort) {
		return postingService.list(memberA, q, status, sort, 1, 20);
	}

	private long newMember() {
		String id = "test-" + UUID.randomUUID();
		return memberService.resolve(new AuthenticatedUser(id, id + "@example.com", List.of()));
	}

	private static PostingSaveReqVo req(String companyName, String url) {
		return req(companyName, url, null, null);
	}

	private static PostingSaveReqVo req(String companyName, String url, LocalDate deadlineDate, String memo) {
		return new PostingSaveReqVo(companyName, "백엔드 개발자", url, null,
			EmploymentType.FULL_TIME, deadlineDate, PostingSource.WANTED, memo);
	}

	private static void assertError(ThrowableAssert.ThrowingCallable call, JobflowErrorCode code) {
		assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,
			e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}
}
