/*
 * 백엔드 API 호출 도구의 본체. 앱은 이 파일의 함수를 직접 쓰지 않고, 맨 아래의 `api` 로만 호출한다.
 * HTTP 요청은 axios 가 보내고, 이 파일은 그 위에서 오류와 401 처리를 우리 규칙으로 맞춘다.
 *
 * 위에서 아래로 한 겹씩 쌓여 있다.
 *   1) 부품        buildUrl, toFormData                    주소(조회 조건 붙이기)와 파일 폼 데이터 만들기
 *   2) 전송        http(axios), 응답 인터셉터, execute      요청을 보낸다. 401 이면 앱이 등록한 처리를 거쳐 한 번 더 보낸다
 *   3) 응답 해석   toApiError, readData                    오류와 공통 응답을 해석해서 data 를 꺼낸다
 *   4) 요청 종류   requestJson, requestUpload, requestDownload
 *                  JSON 주고받기 / 파일 올리고 JSON 받기 / 파일 받기. 보내는 방식과 제한 시간만 다르다
 *   5) 공개        api.get, post, put, delete, upload, download
 *
 * 호출 흐름 (예: api.post)
 *   api.post → requestJson → execute(axios) → readData → 성공이면 data 를 돌려주고, 실패면 ApiError 를 던진다
 *
 * 지키는 규칙
 *   - 실패는 항상 ApiError 로 던진다. (서버 오류 응답, 연결 실패, 시간 초과, 응답 형식 이상 모두)
 *   - 파일 받기(requestDownload)는 성공 응답이 JSON 이 아니라 파일이므로 readData 를 거치지 않는다.
 *     오류일 때만 JSON 오류 본문을 해석한다.
 *   - 401 은 응답 인터셉터 한 곳에서만 처리한다. (앱이 등록한 처리로 토큰을 다시 받고, 같은 요청을 한 번만 다시 보낸다)
 */
import axios, { AxiosError } from "axios";
import type { AxiosRequestConfig, AxiosResponse } from "axios";
import { ApiError, defaultMessage } from "./errors";
import { parseFileName } from "./file";
import type { DownloadedFile, FailResponse, FormFields, QueryParams } from "./types";

declare module "axios" {
	interface AxiosRequestConfig {
		/** 401 때문에 이미 한 번 다시 보낸 요청이면 true. 같은 요청을 계속 다시 보내지 않게 한다. */
		retriedAfter401?: boolean;
	}
}

/** 일반 요청의 응답 대기 제한 (30초) */
const DEFAULT_TIMEOUT_MS = 30 * 1000;
/** 파일을 올리거나 받는 요청의 응답 대기 제한 (5분) */
const FILE_TIMEOUT_MS = 5 * 60 * 1000;

/**
 * 401 을 받았을 때 앱이 하는 일. 토큰을 다시 받아 오는 것이 성공해서 같은 요청을 한 번 더 보낼 수 있으면 true 를 돌려준다.
 * <p>토큰을 어떻게 다시 받을지(경로, 로그인 화면 이동)는 서비스마다 다르므로 앱이 정해서 등록한다. 등록하지 않으면 401 은 그대로 오류가 된다.
 *
 * @param path 401 을 받은 요청의 경로. 로그인 요청처럼 다시 시도할 수 없는 경로를 앱이 걸러낼 때 쓴다.
 */
export type UnauthorizedHandler = (path: string) => Promise<boolean>;

let unauthorizedHandler: UnauthorizedHandler | null = null;

/**
 * 401 처리 방식을 등록한다. 앱이 시작될 때 한 번 부른다. null 을 주면 등록을 해제한다.
 * <p>사용처: 앱의 인증 구성 (템플릿: shared/auth/GatewaySession.tsx. 로그인이 만료되면 화면을 새로 열어 게이트웨이 로그인으로 보낸다)
 */
export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
	unauthorizedHandler = handler;
}

/** 모든 요청이 거치는 axios. 경로는 도메인 루트 기준(/api/...)으로 쓰며, 같은 도메인이라 쿠키는 자동으로 실린다. */
const http = axios.create();

/** 응답 인터셉터: 401 이면 앱이 등록한 처리를 거쳐 같은 요청을 한 번만 다시 보낸다. 401 은 이 한 곳에서만 처리한다. */
http.interceptors.response.use(undefined, async (error: unknown) => {
	if (axios.isAxiosError(error)) {
		const config = error.config;
		if (error.response?.status === 401 && config && !config.retriedAfter401 && unauthorizedHandler) {
			if (await unauthorizedHandler(config.url ?? "")) {
				return http.request({ ...config, retriedAfter401: true });
			}
		}
	}
	throw error;
});

/** 경로 뒤에 조회 조건을 붙인다. 값은 자동으로 인코딩된다. */
function buildUrl(path: string, params?: QueryParams): string {
	if (!params) return path;
	const query = new URLSearchParams();
	for (const [key, value] of Object.entries(params)) {
		if (value !== null && value !== undefined) query.append(key, String(value));
	}
	const text = query.toString();
	if (!text) return path;
	return `${path}${path.includes("?") ? "&" : "?"}${text}`;
}

function toFormData(fields: FormFields): FormData {
	const form = new FormData();
	for (const [name, value] of Object.entries(fields)) {
		for (const item of Array.isArray(value) ? value : [value]) {
			form.append(name, item);
		}
	}
	return form;
}

/** 요청을 보낸다. 실패하면 ApiError 로 바꿔 던진다. */
async function execute(config: AxiosRequestConfig): Promise<AxiosResponse> {
	try {
		return await http.request(config);
	} catch (e) {
		throw await toApiError(e);
	}
}

/** 오류 응답의 본문을 꺼낸다. 파일 받기 요청은 오류 본문도 파일(Blob) 형태로 와서 글자로 바꿔 읽는다. */
async function readFailBody(data: unknown): Promise<Partial<FailResponse> | null> {
	try {
		if (data instanceof Blob) {
			return JSON.parse(await data.text()) as Partial<FailResponse>;
		}
		return data !== null && typeof data === "object" ? (data as Partial<FailResponse>) : null;
	} catch {
		return null; // 본문이 JSON 이 아니면(프록시 오류 등) 기본 문구를 쓴다.
	}
}

/** axios 가 던진 오류를 ApiError 로 바꾼다. JSON 본문이 없으면 상태 코드별 기본 문구를 쓴다. */
async function toApiError(e: unknown): Promise<ApiError> {
	if (e instanceof ApiError) return e;
	if (!axios.isAxiosError(e)) {
		return new ApiError("UNKNOWN_ERROR", "요청을 처리하지 못했습니다.", 0);
	}
	if (e.code === AxiosError.ECONNABORTED || e.code === AxiosError.ETIMEDOUT) {
		return new ApiError("TIMEOUT", "서버 응답이 너무 늦어 요청을 중단했습니다.", 0);
	}
	if (!e.response) {
		return new ApiError("NETWORK_ERROR", "서버에 연결할 수 없습니다.", 0);
	}
	const body = await readFailBody(e.response.data);
	return new ApiError(
		body?.code ?? "UNKNOWN_ERROR",
		body?.message ?? defaultMessage(e.response.status),
		e.response.status,
	);
}

/** 공통 응답에서 data 를 꺼낸다. 실패하면 ApiError 를 던진다. (이 함수에는 성공 상태 코드의 응답만 들어온다) */
function readData<T>(response: AxiosResponse): T {
	const body = response.data as
		{ success?: boolean; code?: string; message?: string | null; data?: T } | string | null;
	if (body === null || typeof body !== "object" || !body.success) {
		const fail = body !== null && typeof body === "object" ? body : null;
		throw new ApiError(
			fail?.code ?? "UNKNOWN_ERROR",
			fail?.message ?? "응답 형식이 올바르지 않습니다.",
			response.status,
		);
	}
	return body.data as T;
}

async function requestJson<T>(method: string, path: string, body?: unknown): Promise<T> {
	const response = await execute({ method, url: path, data: body, timeout: DEFAULT_TIMEOUT_MS });
	return readData<T>(response);
}

async function requestUpload<T>(path: string, fields: FormFields): Promise<T> {
	// Content-Type 을 지정하지 않는다. 브라우저가 multipart 경계값을 붙여 준다.
	const response = await execute({ method: "POST", url: path, data: toFormData(fields), timeout: FILE_TIMEOUT_MS });
	return readData<T>(response);
}

async function requestDownload(path: string, fields?: FormFields): Promise<DownloadedFile> {
	const response = await execute({
		method: fields ? "POST" : "GET",
		url: path,
		data: fields ? toFormData(fields) : undefined,
		responseType: "blob",
		timeout: FILE_TIMEOUT_MS,
	});
	const disposition = response.headers["content-disposition"] as string | undefined;
	return {
		blob: response.data as Blob,
		fileName: parseFileName(disposition ?? null),
	};
}

/**
 * 백엔드 API 호출 도구. 모든 API 호출은 이 객체를 거친다.
 * <p>경로는 도메인 루트 기준(/api/...)으로 쓴다. 로컬에서는 Next 가, 서버에서는 Nginx 가 백엔드로 전달한다.
 * <p>실패하면 항상 {@link ApiError} 를 던진다. 화면에는 {@link getErrorMessage} 로 문구를 꺼내 보여 준다.
 * <p>조회 조건(get 의 params)은 주소에 남아 접근 로그에 기록된다. 개인정보나 비밀값은 params 가 아니라 post 본문으로 보낸다.
 *
 * @example
 * api.get<Card[]>("/api/corpcard/cards");
 * api.get<Page>("/api/aegis/requests", { status: "WAIT", page: 1 });
 * api.post<MaskCardResponse>("/api/corpcard/cards/mask", { cardNo });
 * api.upload<UploadResult>("/api/aegis/transfers", { files: [a, b] });
 * api.download("/api/aegis/docsecurity/release", { file });
 */
export const api = {
	/** 조회. JSON 응답의 data 를 돌려준다. */
	get: <T>(path: string, params?: QueryParams) => requestJson<T>("GET", buildUrl(path, params)),

	/** 등록 등. 본문은 JSON 으로 보낸다. 응답에 값이 없으면 T 를 생략한다. */
	post: <T = void>(path: string, body?: unknown) => requestJson<T>("POST", path, body),

	/** 수정. 본문은 JSON 으로 보낸다. */
	put: <T = void>(path: string, body?: unknown) => requestJson<T>("PUT", path, body),

	/** 삭제 */
	delete: <T = void>(path: string) => requestJson<T>("DELETE", path),

	/** 파일을 올리고 JSON 결과를 받는다. */
	upload: <T = void>(path: string, fields: FormFields) => requestUpload<T>(path, fields),

	/**
	 * 파일을 받는다. fields 를 주면 올린 뒤(POST) 결과 파일을 받고, 주지 않으면 GET 으로 받는다.
	 * <p>받은 파일은 {@link saveFile} 로 저장한다.
	 */
	download: (path: string, fields?: FormFields) => requestDownload(path, fields),
};
