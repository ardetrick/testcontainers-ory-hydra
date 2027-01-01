package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class HttpTimeoutTest {

  private static final Duration SHORT_TIMEOUT = Duration.ofMillis(200);
  private static final Duration TEST_LIMIT = Duration.ofSeconds(5);

  @Test
  void serverThatNeverAnswersTimesOut() throws IOException {
    try (var server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      // The OS completes the connection from the backlog; nothing ever reads or answers it.
      var uri = URI.create("http://127.0.0.1:" + server.getLocalPort() + "/");
      var request = HttpRequest.newBuilder(uri).build();

      assertTimeoutPreemptively(
          TEST_LIMIT,
          () ->
              assertThatThrownBy(() -> Http.send(Http.newClient(), request, SHORT_TIMEOUT))
                  .isInstanceOf(HydraFlowException.class)
                  .hasMessageContaining("timed out")
                  .hasCauseInstanceOf(HttpTimeoutException.class));
    }
  }

  @Test
  void clientsHaveAConnectTimeout() {
    assertThat(Http.newClient().connectTimeout()).contains(Http.CONNECT_TIMEOUT);
  }
}
