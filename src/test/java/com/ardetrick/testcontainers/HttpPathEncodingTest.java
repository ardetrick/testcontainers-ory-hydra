package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HttpPathEncodingTest {

  @ParameterizedTest
  @CsvSource({
    "plain-id_1.0, plain-id_1.0",
    "my app, my%20app",
    "a+b, a%2Bb",
    "a%b, a%25b",
    "a/b, a%2Fb",
    "a?b, a%3Fb",
    "a#b, a%23b",
    "é, %C3%A9",
    "., %2E",
    ".., %2E%2E",
    "..., ...",
  })
  void encodesPathSegments(String value, String expected) {
    assertThat(Http.encodePathSegment(value)).isEqualTo(expected);
    // URI.resolve must neither decode the segment nor normalize it away.
    assertThat(URI.create("http://localhost:4445").resolve("/clients/" + expected).getRawPath())
        .isEqualTo("/clients/" + expected);
  }
}
