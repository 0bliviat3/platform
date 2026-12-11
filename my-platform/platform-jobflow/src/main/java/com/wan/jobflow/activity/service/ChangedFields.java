package com.wan.jobflow.activity.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 수정 전후를 비교해 바뀐 컬럼 이름을 모은다. 값은 모으지 않는다. (기획서 ACTIVITY) */
public final class ChangedFields {

	private final List<String> columns = new ArrayList<>();

	public ChangedFields compare(String column, Object before, Object after) {
		if (!Objects.equals(before, after)) {
			columns.add(column);
		}
		return this;
	}

	public boolean isEmpty() {
		return columns.isEmpty();
	}

	public boolean contains(String column) {
		return columns.contains(column);
	}

	/** ACTIVITY.CHANGED_FIELDS 에 넣을 값. 바뀐 것이 없으면 null */
	public String joined() {
		return columns.isEmpty() ? null : String.join(",", columns);
	}
}
