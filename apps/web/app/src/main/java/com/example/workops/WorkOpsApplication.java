package com.example.workops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** WorkOps server application entry point. */
@SpringBootApplication
@EnableScheduling
public class WorkOpsApplication {

  public static void main(String[] args) {
    SpringApplication.run(WorkOpsApplication.class, args);
  }
}
