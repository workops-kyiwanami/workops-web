package com.example.workops.api;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.example.workops.admin.user.model.UserCopy;
import com.example.workops.admin.user.service.UserQueryService;
import com.example.workops.asset.intake.model.AssetIntakeRegistration;
import com.example.workops.asset.intake.service.AssetIntakeCommandService;
import com.example.workops.asset.model.AssetOption;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/** api が request・asset・利用者で使ってよいのは、他のアプリ向けに用意した Service とモデルだけ。 */
class ApiModuleDependencyTests {

  private final JavaClasses classes =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("com.example.workops.api");

  @Test
  void apiUsesOnlyServicesPreparedForOtherApps() {
    noClasses()
        .that()
        .resideInAPackage("com.example.workops.api..")
        .and()
        .doNotHaveSimpleName("ApiServiceConfig")
        .should()
        .dependOnClassesThat(
            resideInAnyPackage(
                    "com.example.workops.request..",
                    "com.example.workops.asset..",
                    "com.example.workops.admin..")
                .and(not(resideInAnyPackage("com.example.workops.request.purchase..")))
                .and(not(type(AssetIntakeCommandService.class)))
                .and(not(type(AssetIntakeRegistration.class)))
                .and(not(type(AssetOption.class)))
                .and(not(type(UserQueryService.class)))
                .and(not(type(UserCopy.class))))
        .check(classes);
  }
}
