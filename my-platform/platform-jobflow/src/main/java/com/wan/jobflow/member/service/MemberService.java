package com.wan.jobflow.member.service;

import com.wan.core.security.AuthenticatedUser;
import com.wan.jobflow.member.dto.res.MeResVo;
import com.wan.jobflow.member.enums.AuthProvider;
import com.wan.jobflow.member.mapper.MemberMapper;
import com.wan.jobflow.member.mapper.MemberRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 회원. 가입 API 는 없다. 로그인 사용자의 첫 요청에서 회원을 만든다. (기획 F1)
 * <p>트랜잭션 밖에서 실행한다 (NOT_SUPPORTED). 트랜잭션 안에서는 처음 조회한 시점의 데이터만 보여서,
 * 같은 사용자의 첫 요청이 동시에 오면 insert 가 "Record has changed since last read" 로 실패한다. (MariaDB 11.6 이상)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberService {

	/** 마지막 접속 시각을 이 간격보다 자주 고치지 않는다. 고치면 조회 요청마다 DB 쓰기가 생긴다. */
	private static final Duration LOGIN_TOUCH_INTERVAL = Duration.ofHours(1);

	private final MemberMapper memberMapper;

	/**
	 * 로그인 사용자의 회원 ID. 없으면 만든다. 모든 기능이 이 값으로 데이터를 찾는다.
	 *
	 * @param user {@code @AuthenticationPrincipal} 로 받은 값
	 * @return MEMBER_ID
	 */
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public long resolve(AuthenticatedUser user) {
		return resolveRow(user).memberId();
	}

	/** GET /me */
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public MeResVo me(AuthenticatedUser user) {
		MemberRow row = resolveRow(user);
		return new MeResVo(row.email(), row.name());
	}

	private MemberRow resolveRow(AuthenticatedUser user) {
		AuthenticatedUser login = AuthenticatedUser.required(user);
		String provider = AuthProvider.GOOGLE.value();
		String email = requireEmail(login);
		String name = null; // 게이트웨이가 이름을 넘기지 않는다. (oauth2-proxy 연결 때 정한다)

		MemberRow row = memberMapper.findByProvider(provider, login.getId());
		if (row == null) {
			memberMapper.insert(provider, login.getId(), email, name);
			row = memberMapper.findByProvider(provider, login.getId());
			if (row == null) {
				throw new IllegalStateException("회원을 만든 뒤에도 찾을 수 없습니다.");
			}
			// 동시에 온 첫 요청끼리는 두 번 남을 수 있다. 이메일은 남기지 않는다.
			log.info("회원 생성 memberId={}", row.memberId());
			return row;
		}
		if (needUpdate(row, email, name)) {
			memberMapper.updateLogin(row.memberId(), email, name);
			return new MemberRow(row.memberId(), email, name, LocalDateTime.now());
		}
		return row;
	}

	/** 이메일이나 이름이 바뀌었거나, 마지막 접속 기록이 오래되었으면 갱신한다. */
	private static boolean needUpdate(MemberRow row, String email, String name) {
		return !Objects.equals(row.email(), email)
			|| !Objects.equals(row.name(), name)
			|| row.lastLoginAt().isBefore(LocalDateTime.now().minus(LOGIN_TOUCH_INTERVAL));
	}

	/** MEMBER.EMAIL 은 필수다. 없으면 게이트웨이 설정 문제이므로 500 으로 드러낸다. */
	private static String requireEmail(AuthenticatedUser user) {
		if (user.getEmail() == null) {
			throw new IllegalStateException("게이트웨이가 이메일 헤더를 넘기지 않았습니다.");
		}
		return user.getEmail();
	}
}
