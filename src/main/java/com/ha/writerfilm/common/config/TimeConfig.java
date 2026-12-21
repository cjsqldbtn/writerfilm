package com.ha.writerfilm.common.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 날짜 경계(오늘, 집필일)는 사용자 로컬 시간대 기준으로 처리한다(설계서 5.7).
 * 서비스에서는 LocalDate.now(clock)처럼 이 Clock을 주입받아 사용한다(테스트 시 고정 가능).
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock appClock(@Value("${app.time-zone:Asia/Seoul}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
