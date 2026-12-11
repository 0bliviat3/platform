package com.wan.jobflow.posting.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface PostingMapper {
	List<PostingListRow> findList(PostingSearch search);

	long countList(PostingSearch search);

	/** 탭 개수. 검색어(q)는 반영하고 탭(status)은 반영하지 않는다. */
	PostingCountRow countByStatus(long memberId, String q);

	/** @return 없거나 남의 공고면 null */
	PostingRow findById(long memberId, long postingId);

	/** 보관한 공고도 찾는다. URL 유일키는 보관한 공고에도 걸려 있기 때문이다. */
	Long findIdByUrl(long memberId, String url);

	void insert(PostingParam param);

	/** @return 찾은 행 수. 0 이면 없거나 남의 공고 */
	int update(PostingParam param);

	/** @return 찾은 행 수. 이미 보관했어도 1 */
	int archive(long memberId, long postingId);

	int delete(long memberId, long postingId);

}
