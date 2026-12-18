package com.meridiatrack.backlogmcp;

import java.nio.file.Path;
import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.meridiatrack.backlogmcp.backlog.BacklogRepository;

@Configuration
public class BacklogConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public BacklogRepository backlogRepository(@Value("${backlog.file}") String backlogFile) {
        return new BacklogRepository(Path.of(backlogFile));
    }
}
