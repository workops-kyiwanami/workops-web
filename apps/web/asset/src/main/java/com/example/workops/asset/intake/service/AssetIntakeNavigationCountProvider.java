package com.example.workops.asset.intake.service;

import com.example.workops.common.web.NavigationCountProvider;
import org.springframework.stereotype.Service;

/** 左パネルの「受け入れ待ち」に、確定を待っている件数を渡す。 */
@Service
public class AssetIntakeNavigationCountProvider implements NavigationCountProvider {

  private final AssetIntakeCommandService assetIntakeCommandService;

  public AssetIntakeNavigationCountProvider(AssetIntakeCommandService assetIntakeCommandService) {
    this.assetIntakeCommandService = assetIntakeCommandService;
  }

  @Override
  public long countPendingAssetIntakes() {
    return assetIntakeCommandService.countPending();
  }
}
