package com.example.workops.request;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.example.workops.asset.model.AssetOption;
import com.example.workops.asset.service.AssetQueryService;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/** request モジュールが asset モジュールの {@link AssetQueryService} と {@link AssetOption} だけを使うことを確かめる。 */
class RequestModuleDependencyTests {

  private final JavaClasses requestClasses =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("com.example.workops.request");

  @Test
  void requestDependsOnlyOnAssetQueryServiceAndAssetOption() {
    noClasses()
        .that()
        .resideInAPackage("com.example.workops.request..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("com.example.workops.asset..")
                .and(not(type(AssetQueryService.class)))
                .and(not(type(AssetOption.class))))
        .check(requestClasses);
  }
}
