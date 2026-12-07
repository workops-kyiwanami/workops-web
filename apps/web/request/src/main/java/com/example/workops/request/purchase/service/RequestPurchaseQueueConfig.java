package com.example.workops.request.purchase.service;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * 購買の承認キューへ送るSQS clientを構成する。
 *
 * <p>キューのURLが空（localなど）のときは作らず、送信待ちはDBに残る。
 */
@Configuration
@ConditionalOnExpression(RequestPurchaseQueueConfig.QUEUE_CONFIGURED)
public class RequestPurchaseQueueConfig {

  static final String QUEUE_CONFIGURED = "!'${workops.purchase.approval-queue-url:}'.isEmpty()";

  @Bean
  SqsClient purchaseApprovalSqsClient(@Value("${AWS_REGION}") String region) {
    return SqsClient.builder()
        .region(Region.of(region))
        .overrideConfiguration(
            ClientOverrideConfiguration.builder()
                .apiCallAttemptTimeout(Duration.ofSeconds(5))
                .apiCallTimeout(Duration.ofSeconds(20))
                .build())
        .build();
  }
}
