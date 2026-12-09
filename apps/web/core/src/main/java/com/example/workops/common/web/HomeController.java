package com.example.workops.common.web;

import com.example.workops.common.security.CurrentUserProvider;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * トップ画面を表示するController。
 *
 * <p>アプリごとのタイルと配下の画面は、{@link NavigationModelAdvice} が渡す {@code nav} の権限で出し分ける。
 */
@Controller
public class HomeController {

  /** トップの見出しの下に出す1文。 */
  private static final String HOME_LEAD_TEXT = "使う業務を選んでください。";

  private final CurrentUserProvider currentUserProvider;

  public HomeController(CurrentUserProvider currentUserProvider) {
    this.currentUserProvider = currentUserProvider;
  }

  @GetMapping("/")
  public String index(Model model) {
    currentUserProvider.requireCurrentUser();
    model.addAttribute("homeLeadText", HOME_LEAD_TEXT);
    return "index";
  }
}
