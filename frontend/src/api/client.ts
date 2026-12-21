import axios, { AxiosError } from 'axios';

const TOKEN_KEY = 'writerfilm.token';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

/** 백엔드 공통 오류 응답 {status, message} */
export interface ApiErrorBody {
  status: number;
  message: string;
  [extra: string]: unknown;
}

/** 모든 API 호출은 이 인스턴스를 사용한다. /api는 Vite 프록시로 Spring Boot(8090)에 전달된다. */
export const api = axios.create({ baseURL: '/api' });

api.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

/** 401을 받으면 토큰을 지우고 'auth:expired' 이벤트를 보낸다(AuthProvider가 로그인 화면으로 보냄). */
api.interceptors.response.use(
  (res) => res,
  (error: AxiosError<ApiErrorBody>) => {
    if (error.response?.status === 401 && !error.config?.url?.startsWith('/auth/')) {
      tokenStore.clear();
      window.dispatchEvent(new Event('auth:expired'));
    }
    return Promise.reject(error);
  },
);

/** 화면에 보여줄 오류 메시지 추출 */
export function errorMessage(error: unknown, fallback = '요청을 처리하지 못했습니다.'): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    if (error.response?.data?.message) return error.response.data.message;
    if (!error.response) return '서버에 연결할 수 없습니다.';
  }
  return fallback;
}

/** 오류 HTTP 상태 코드 (없으면 undefined) */
export function errorStatus(error: unknown): number | undefined {
  return axios.isAxiosError(error) ? error.response?.status : undefined;
}
