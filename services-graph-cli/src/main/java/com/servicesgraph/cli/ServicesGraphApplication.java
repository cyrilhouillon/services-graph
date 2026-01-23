package com.servicesgraph.cli;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the services-graph CLI application.
 *
 * <p>This application provides both CLI commands (analyze, serve)
 * and a web server for visualizing the dependency graph.
 */
@SpringBootApplication
public class ServicesGraphApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServicesGraphApplication.class, args);
    }
}
