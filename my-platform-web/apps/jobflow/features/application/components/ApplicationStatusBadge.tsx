import { cn } from "@wan/ui";
import { APPLICATION_STATUS_LABEL, type ApplicationStatus } from "../types";

const STATUS_STYLE: Record<ApplicationStatus, string> = {
	ACTIVE: "bg-primary/10 text-primary",
	PASSED: "bg-success-bg text-success",
	FAILED: "bg-danger-bg text-danger",
	WITHDRAWN: "bg-page text-ink-muted",
};

/** 지원 상태 배지. 목록과 상세가 같이 쓴다. */
export function ApplicationStatusBadge({ status }: { status: ApplicationStatus }) {
	return (
		<span className={cn("rounded px-2 py-0.5 text-sm", STATUS_STYLE[status])}>
			{APPLICATION_STATUS_LABEL[status]}
		</span>
	);
}
