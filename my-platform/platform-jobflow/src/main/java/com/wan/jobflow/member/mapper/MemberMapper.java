package com.wan.jobflow.member.mapper;

import org.apache.ibatis.annotations.Mapper;

/** 회원. SQL 은 resources/mapper/member/MemberMapper.xml */
@Mapper
public interface MemberMapper {

	/** 로그인 사용자로 회원을 찾는다. 없으면 null */
	MemberRow findByProvider(String provider, String providerUserId);

	/**
	 * 회원을 만든다. 같은 사용자가 동시에 만들어 이미 있으면 아무것도 바꾸지 않는다.
	 * 만들었는지 여부는 알려주지 않으므로 (드라이버가 중복이어도 1 을 돌려준다) 이어서 {@link #findByProvider} 로 다시 찾는다.
	 */
	void insert(String provider, String providerUserId, String email, String name);

	/** 이메일, 이름, 마지막 접속 시각을 갱신한다. */
	int updateLogin(long memberId, String email, String name);
}
