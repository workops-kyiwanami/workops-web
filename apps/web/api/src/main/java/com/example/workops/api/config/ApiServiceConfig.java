package com.example.workops.api.config;

import com.example.workops.admin.user.service.UserQueryService;
import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.asset.service.AssetCommandService;
import com.example.workops.asset.service.AssetQueryService;
import com.example.workops.common.config.MyBatisConfig;
import com.example.workops.common.logging.OperationLogger;
import com.example.workops.common.logging.RequestIdMdcFilter;
import com.example.workops.common.security.CurrentUserProvider;
import com.example.workops.request.purchase.service.RequestPurchaseService;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** workops-api が使う Service だけを取り込む。画面と Cognito のログインは取り込まない。 */
@Configuration
@Import({
  MyBatisConfig.class,
  OperationLogger.class,
  RequestIdMdcFilter.class,
  CurrentUserProvider.class,
  UserQueryService.class,
  AssetQueryService.class,
  AssetCommandService.class,
  AssetIntakeCommandService.class,
  RequestPurchaseService.class
})
public class ApiServiceConfig {}
