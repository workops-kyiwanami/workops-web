package com.example.workops.request;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/** request モジュールが asset モジュールの公開インターフェースだけを使うことを確かめる。 */
class RequestModuleDependencyTests {

  private final JavaClasses requestClasses =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("com.example.workops.request");

  @Test
  void requestDependsOnlyOnAssetApi() {
    noClasses()
        .that()
        .resideInAPackage("com.example.workops.request..")
        .should()
        .dependOnClassesThat(
            resideInAPackage("com.example.workops.asset..")
                .and(not(resideInAPackage("com.example.workops.asset.api.."))))
        .check(requestClasses);
  }
}
