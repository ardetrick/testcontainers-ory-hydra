package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.Test;

class AuthorizationCodeFlowTest {

  private final AuthorizationCodeFlow flow =
      new AuthorizationCodeFlow(
          URI.create("http://localhost:4444"), URI.create("http://localhost:4445"));

  @Test
  void rejectLoginRequiresAnErrorCode() {
    assertThatThrownBy(() -> flow.rejectLogin(null, "denied"))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("error must not be null");
  }

  @Test
  void rejectConsentRequiresAnErrorCode() {
    assertThatThrownBy(() -> flow.rejectConsent(null, "denied"))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("error must not be null");
  }

  @Test
  void rejectionDescriptionIsOptional() {
    assertThatCode(
            () -> flow.rejectLogin("login_required", null).rejectConsent("access_denied", null))
        .doesNotThrowAnyException();
  }
}
