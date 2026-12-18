package com.meridiatrack.backlogmcp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Serveur MCP backlog-mcp : expose le Product Backlog MéridiaTrack aux agents Claude Code.
 */
@SpringBootApplication
public class BacklogMcpApplication {

    public static void main(String[] args) {
        SpringApplication.run(BacklogMcpApplication.class, args);
    }
}
