import { api, tokenStore } from './client';

export interface Member {
  memberId: number;
  loginId: string;
  penName: string;
}

export const authApi = {
  setupStatus: () => api.get<{ initialized: boolean }>('/auth/setup-status').then((r) => r.data),
  setup: (body: { loginId: string; password: string; penName: string }) =>
    api.post<Member>('/auth/setup', body).then((r) => r.data),
  /** 성공 시 Authorization 헤더의 JWT를 저장한다 */
  login: async (body: { loginId: string; password: string }) => {
    const res = await api.post<Member>('/auth/login', body);
    const header = res.headers['authorization'] as string | undefined;
    if (!header?.startsWith('Bearer ')) throw new Error('토큰을 받지 못했습니다.');
    tokenStore.set(header.substring(7));
    return res.data;
  },
  me: () => api.get<Member>('/members/me').then((r) => r.data),
  updatePenName: (penName: string) => api.put<Member>('/members/me', { penName }).then((r) => r.data),
  changePassword: (currentPassword: string, newPassword: string) =>
    api.put<void>('/members/me/password', { currentPassword, newPassword }),
};
