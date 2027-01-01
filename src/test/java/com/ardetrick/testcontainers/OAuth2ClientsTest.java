package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OAuth2ClientsTest {

  // Nothing listens here: an invalid registration must be rejected before any request is sent.
  private static final URI UNREACHABLE = URI.create("http://127.0.0.1:1");

  @ParameterizedTest
  @ValueSource(strings = {"", " "})
  void rejectsABlankClientId(String clientId) {
    assertRejected(Map.of("client_id", clientId));
  }

  @Test
  void rejectsAMissingClientId() {
    assertRejected(Map.of());
  }

  private static void assertRejected(Map<String, Object> registration) {
    assertThatThrownBy(() -> OAuth2Clients.createOrReplace(UNREACHABLE, registration))
        .isInstanceOf(HydraFlowException.class)
        .hasMessageContaining("requires a non-blank client_id");
  }
}
