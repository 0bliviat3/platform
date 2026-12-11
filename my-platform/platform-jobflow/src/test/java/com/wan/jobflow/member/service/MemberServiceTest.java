package com.wan.jobflow.member.service;

import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.member.service.MemberService;
import com.wan.jobflow.support.JobflowIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JobflowIntegrationTest
class MemberServiceTest {

	@Autowired
	MemberService memberService;

	@Test
	@DisplayName("첫 요청에서 회원을 만들고, 다음 요청은 같은 회원 ID를 받는다.")
	void resolveCreateOnce() {
		AuthenticatedUser user = newUser();

		long first = memberService.resolve(user);
		long second = memberService.resolve(user);

		assertThat(second).isEqualTo(first);
	}

	@Test
	@DisplayName("다른 사용자는 다른 회원 ID를 받는다.")
	void differentUsersGetDifferentIds() {
		assertThat(memberService.resolve(newUser())).isNotEqualTo(memberService.resolve(newUser()));
	}

	@Test
	@DisplayName("같은 사용자의 첫 요청이 동시에 와도 회원은 하나만 생긴다.")
	void concurrentFirstRequests() throws Exception {
		AuthenticatedUser user = newUser();
		int threads = 8;
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Long>> results = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				results.add(pool.submit(() -> {
					start.await();
					return memberService.resolve(user);
				}));
			}
			start.countDown();

			Set<Long> ids = new HashSet<>();
			for (Future<Long> result : results) {
				ids.add(result.get()); // 한 스레드라도 실패하면 여기서 예외로 테스트가 실패한다
			}

			assertThat(ids).hasSize(1);

		} finally {
			pool.shutdownNow();
		}
	}

	@Test
	@DisplayName("게이트웨이가 이메일을 넘기지 않으면 실패한다.")
	void emailRequired() {
		AuthenticatedUser user = new AuthenticatedUser("test-" + UUID.randomUUID(), null, List.of());

		assertThatThrownBy(() -> memberService.resolve(user)).isInstanceOf(IllegalStateException.class);
	}

	/** 테스트마다 새 사용자. 다른 테스트가 만든 데이터와 섞이지 않는다. */
	private static AuthenticatedUser newUser() {
		String id = "test-" + UUID.randomUUID();
		return new AuthenticatedUser(id, id + "@example.com", List.of());
	}

}
