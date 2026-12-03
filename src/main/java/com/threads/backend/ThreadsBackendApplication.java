package com.threads.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync

@EnableScheduling
public class ThreadsBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThreadsBackendApplication.class, args);

    }
}
