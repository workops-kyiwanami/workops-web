package com.example.workops.request.purchase.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 購買への送信待ちを10秒ごとに送る。 */
@Component
@ConditionalOnExpression(RequestPurchaseQueueConfig.QUEUE_CONFIGURED)
public class RequestPurchaseOutboxScheduler {

  private final RequestPurchaseOutboxSender requestPurchaseOutboxSender;

  public RequestPurchaseOutboxScheduler(RequestPurchaseOutboxSender requestPurchaseOutboxSender) {
    this.requestPurchaseOutboxSender = requestPurchaseOutboxSender;
  }

  @Scheduled(fixedDelay = 10_000)
  void sendPending() {
    requestPurchaseOutboxSender.sendPending();
  }
}
