package com.example.workops.request.purchase.service;

import com.example.workops.request.purchase.mapper.RequestPurchaseMapper;
import com.example.workops.request.purchase.model.RequestPurchaseOutboxItem;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * 購買への送信待ちを SQS に送り、送信済みにする。
 *
 * <p>行を {@code FOR UPDATE SKIP LOCKED} で取るため、複数のタスクが同時に動いても同じ行を二重に取らない。送信後にコミットが失敗すると同じ承認を
 * もう一度送るが、購買は会社IDと申請IDで重複を捨てる。
 */
@Service
@ConditionalOnExpression(RequestPurchaseQueueConfig.QUEUE_CONFIGURED)
public class RequestPurchaseOutboxSender {

  static final int BATCH_SIZE = 10;

  private final RequestPurchaseMapper requestPurchaseMapper;
  private final SqsClient sqsClient;
  private final String queueUrl;

  public RequestPurchaseOutboxSender(
      RequestPurchaseMapper requestPurchaseMapper,
      SqsClient sqsClient,
      @Value("${workops.purchase.approval-queue-url}") String queueUrl) {
    this.requestPurchaseMapper = requestPurchaseMapper;
    this.sqsClient = sqsClient;
    this.queueUrl = queueUrl;
  }

  /**
   * 未送信の承認を最大 {@value #BATCH_SIZE} 件送る。
   *
   * @return 送った件数
   */
  @Transactional
  public int sendPending() {
    List<RequestPurchaseOutboxItem> items =
        requestPurchaseMapper.findUnsentOutboxForUpdate(BATCH_SIZE);
    for (RequestPurchaseOutboxItem item : items) {
      sqsClient.sendMessage(
          request ->
              request
                  .queueUrl(queueUrl)
                  .messageBody(
                      "{\"companyId\":%d,\"requestId\":%d}"
                          .formatted(item.companyId(), item.requestId())));
      requestPurchaseMapper.markOutboxSent(item.id());
    }
    return items.size();
  }
}
