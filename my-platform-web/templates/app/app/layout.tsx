import type { Metadata } from "next";
import { AppShell } from "@/layouts/AppShell";
import { GatewaySession } from "@/shared/auth/GatewaySession";
import { QueryProvider } from "@/shared/query/QueryProvider";
import "./globals.css";

export const metadata: Metadata = {
	title: "__TITLE__",
	description: "__TITLE__",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
	return (
		<html lang="ko">
			<body>
				<QueryProvider>
					<GatewaySession />
					<AppShell>{children}</AppShell>
				</QueryProvider>
			</body>
		</html>
	);
}
