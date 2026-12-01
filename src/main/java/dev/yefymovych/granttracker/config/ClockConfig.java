package dev.yefymovych.granttracker.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /**
     * Every "what day is it?" question in the code goes through this bean instead of
     * calling LocalDate.now() directly, so tests can replace it with a fixed clock.
     * The system default zone is used because deadlines are calendar dates in the
     * organisation's local time.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
