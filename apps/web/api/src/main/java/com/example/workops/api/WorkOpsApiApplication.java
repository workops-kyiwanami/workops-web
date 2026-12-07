package com.example.workops.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * workops-api の起動クラス。
 *
 * <p>他のアプリが呼ぶ API だけを動かす。取り込む Service は {@code ApiServiceConfig} で決める。
 */
@SpringBootApplication
public class WorkOpsApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(WorkOpsApiApplication.class, args);
  }
}
