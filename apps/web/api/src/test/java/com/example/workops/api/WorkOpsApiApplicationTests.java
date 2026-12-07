package com.example.workops.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.workops.api.request.PurchaseRequestApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** workops-api が、画面やログインの Bean なしで起動することを確かめる。 */
@SpringBootTest
class WorkOpsApiApplicationTests {

  @MockitoBean private JwtDecoder jwtDecoder;

  @Autowired private ApplicationContext applicationContext;

  @Test
  void contextLoadsWithoutWebScreens() {
    assertThat(applicationContext.getBean(PurchaseRequestApiController.class)).isNotNull();
    assertThat(applicationContext.containsBean("cognitoSecurityFilterChain")).isFalse();
    // Screen controllers of core, request and asset must not be loaded into workops-api.
    assertThat(applicationContext.getBeansWithAnnotation(org.springframework.stereotype.Controller.class).values())
        .map(bean -> bean.getClass().getPackageName())
        .filteredOn(packageName -> packageName.startsWith("com.example.workops"))
        .allSatisfy(packageName -> assertThat(packageName).startsWith("com.example.workops.api"));
  }
}
