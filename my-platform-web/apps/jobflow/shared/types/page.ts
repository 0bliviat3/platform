/** 목록 응답. (백엔드: com.wan.jobflow.common.dto.PageResVo) counts 는 탭 개수이며 목록마다 모양이 다르다. */
export interface Page<T, C> {
	items: T[];
	page: number;
	size: number;
	total: number;
	counts: C;
}
