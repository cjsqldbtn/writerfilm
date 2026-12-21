package com.ha.writerfilm.dashboard;

import com.ha.writerfilm.dashboard.dto.DashboardResponse;

/** 대시보드 (설계서 5.1) - 읽기 전용 */
public interface DashboardService {
    DashboardResponse getDashboard(Long memberId);
}
