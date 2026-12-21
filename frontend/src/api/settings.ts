import { api } from './client';

/** 백엔드 MemberSettings / MemberSettingsRequest - 회원별 집필 설정 (설계서 5.3, 5.7, 12) */
export interface MemberSettings {
  /** 스트릭 집필일로 인정하는 하루 최소 추가 글자 수 (0 ~ 100,000) */
  minDailyCount: number;
  /** 글자 수에 공백 포함 여부 - 바꾸면 모든 회차 글자 수를 다시 계산한다 */
  countSpaces: boolean;
  /** 마감일 당일을 집필 가능일에 포함 */
  includeDeadlineDay: boolean;
  /** 토·일을 휴식일(주말 제외)로 처리 */
  excludeWeekends: boolean;
}

/** MemberSettingsPolicy: CK_MEMBER_MIN_DAILY */
export const MIN_DAILY_COUNT_MIN = 0;
export const MIN_DAILY_COUNT_MAX = 100_000;

export const settingsApi = {
  get: () => api.get<MemberSettings>('/members/me/settings').then((r) => r.data),
  update: (body: MemberSettings) => api.put<MemberSettings>('/members/me/settings', body).then((r) => r.data),
};
