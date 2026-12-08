package com.example.workops.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templateresolver.StringTemplateResolver;

/** layout の statusBadge が、状態コードからデザインシステムの色を選ぶことを、実際に描画して確かめる。 */
class StatusBadgeFragmentTests {

  private final SpringTemplateEngine templateEngine = templateEngine();

  @ParameterizedTest
  @CsvSource({
    "APPROVED, text-success-emphasis bg-success-subtle",
    "DELIVERED, text-success-emphasis bg-success-subtle",
    "AVAILABLE, text-success-emphasis bg-success-subtle",
    "ACTIVE, text-success-emphasis bg-success-subtle",
    "SUBMITTED, text-primary-emphasis bg-primary-subtle",
    "ORDERED, text-primary-emphasis bg-primary-subtle",
    "LENT, text-primary-emphasis bg-primary-subtle",
    "AWAITING_ARRANGEMENT, text-warning-emphasis bg-warning-subtle",
    "REPAIRING, text-warning-emphasis bg-warning-subtle",
    "REJECTED, text-danger-emphasis bg-danger-subtle",
    "DRAFT, text-secondary-emphasis bg-secondary-subtle",
    "WITHDRAWN, text-body-secondary border fw-normal",
    "CANCELLED, text-body-secondary border fw-normal",
    "DISPOSED, text-body-secondary border fw-normal",
    "DELETED, text-body-secondary border fw-normal"
  })
  void statusCodeSelectsDesignSystemTone(String code, String expectedClasses) {
    Context context = new Context();
    context.setVariable("code", code);

    String html =
        templateEngine.process(
            "<div th:replace=\"~{layout :: statusBadge(${code}, '状態')}\"></div>", context);

    assertThat(html).contains("class=\"badge " + expectedClasses + "\"");
  }

  private static SpringTemplateEngine templateEngine() {
    ClassLoaderTemplateResolver fileResolver = new ClassLoaderTemplateResolver();
    fileResolver.setPrefix("templates/");
    fileResolver.setSuffix(".html");
    fileResolver.setTemplateMode(TemplateMode.HTML);
    fileResolver.setCheckExistence(true);
    fileResolver.setOrder(1);
    StringTemplateResolver stringResolver = new StringTemplateResolver();
    stringResolver.setTemplateMode(TemplateMode.HTML);
    stringResolver.setOrder(2);
    SpringTemplateEngine engine = new SpringTemplateEngine();
    engine.addTemplateResolver(fileResolver);
    engine.addTemplateResolver(stringResolver);
    return engine;
  }
}
