package com.example.workops.asset.service;

import com.example.workops.asset.api.AssetLookup;
import com.example.workops.asset.api.AssetSummary;
import com.example.workops.asset.mapper.AssetMapper;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** {@link AssetLookup} の実装。会社境界は呼び出し元が渡す {@code companyId} で守る。 */
@Service
public class AssetLookupService implements AssetLookup {

  private final AssetMapper assetMapper;

  public AssetLookupService(AssetMapper assetMapper) {
    this.assetMapper = assetMapper;
  }

  @Override
  public List<AssetSummary> findSelectableAssets(Long companyId) {
    return assetMapper.findSelectableSummariesByCompanyId(companyId);
  }

  @Override
  public boolean existsSelectableAsset(Long assetId, Long companyId) {
    return assetMapper.existsSelectableAssetByIdAndCompanyId(assetId, companyId);
  }

  @Override
  public Map<Long, AssetSummary> findByIds(Long companyId, Collection<Long> assetIds) {
    List<Long> ids = assetIds.stream().filter(Objects::nonNull).distinct().toList();
    if (ids.isEmpty()) {
      return Collections.emptyMap();
    }
    // Map.of() rejects null keys on get, and callers look up requests without a linked asset.
    return assetMapper.findSummariesByIdsAndCompanyId(companyId, ids).stream()
        .collect(Collectors.toMap(AssetSummary::id, Function.identity()));
  }
}
