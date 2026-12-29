import { StatusTabs, type StatusTab } from "@/shared/components/StatusTabs";
import { APPLICATION_STATUS_LABEL, type ApplicationCount, type ApplicationStatusFilter } from "../types";

const TABS: StatusTab<ApplicationStatusFilter, ApplicationCount>[] = [
	{ value: "ALL", label: "전체", count: "all" },
	{ value: "ACTIVE", label: APPLICATION_STATUS_LABEL.ACTIVE, count: "active" },
	{ value: "PASSED", label: APPLICATION_STATUS_LABEL.PASSED, count: "passed" },
	{ value: "FAILED", label: APPLICATION_STATUS_LABEL.FAILED, count: "failed" },
	{ value: "WITHDRAWN", label: APPLICATION_STATUS_LABEL.WITHDRAWN, count: "withdrawn" },
];

interface ApplicationStatusTabsProps {
	value: ApplicationStatusFilter;
	/** 아직 첫 응답 전이면 없다 */
	counts?: ApplicationCount;
	onChange: (value: ApplicationStatusFilter) => void;
}

export function ApplicationStatusTabs(props: ApplicationStatusTabsProps) {
	return <StatusTabs label="지원 상태" tabs={TABS} {...props} />;
}
