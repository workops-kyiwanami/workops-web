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

  /**
   * Top page lead text is supplied by the controller so daily web copy changes exercise backend
   * rendering.
   */
  private static final String HOME_LEAD_TEXT = "申請管理と資産管理の日常業務を一つの画面から始められます。";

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
