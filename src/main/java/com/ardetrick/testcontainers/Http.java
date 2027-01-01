package com.ardetrick.testcontainers;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Small HTTP helpers shared by the OAuth flows. */
final class Http {

  static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
  static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

  private Http() {}

  static HttpClient newClient() {
    return newClientBuilder().build();
  }

  /** Returns a builder with the connect timeout set, for callers that need further options. */
  static HttpClient.Builder newClientBuilder() {
    return HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT);
  }

  static HttpResponse<String> send(HttpClient http, HttpRequest request) {
    return send(http, request, REQUEST_TIMEOUT);
  }

  /**
   * Sends the request, allowing {@code timeout} for the response headers to arrive. Reading the
   * body is not necessarily covered; that depends on the JDK.
   */
  static HttpResponse<String> send(HttpClient http, HttpRequest request, Duration timeout) {
    HttpRequest timedRequest =
        HttpRequest.newBuilder(request, (name, value) -> true).timeout(timeout).build();
    try {
      return http.send(timedRequest, HttpResponse.BodyHandlers.ofString());
    } catch (HttpTimeoutException e) {
      throw new HydraFlowException("Request to " + request.uri() + " timed out", e);
    } catch (IOException e) {
      throw new HydraFlowException("Request to " + request.uri() + " failed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new HydraFlowException("Request to " + request.uri() + " was interrupted", e);
    }
  }

  /**
   * Form-encodes the value (space becomes {@code +}), for form bodies, query strings and Basic
   * credentials. Use {@link #encodePathSegment} for paths, where {@code +} is a literal plus.
   */
  static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  /** Percent-encodes the value for use as a single URI path segment. */
  static String encodePathSegment(String value) {
    // "." and ".." would be normalized away as relative path segments if left as they are.
    if (value.equals(".") || value.equals("..")) {
      return value.replace(".", "%2E");
    }
    // A literal plus is already %2B at this point, so every remaining "+" stands for a space.
    return encode(value).replace("+", "%20");
  }

  static String decode(String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  /** Returns whether the status code is in the 2xx (success) class. */
  static boolean is2xx(int statusCode) {
    return statusCode / 100 == 2;
  }

  /** Returns whether the status code is in the 3xx (redirection) class. */
  static boolean is3xx(int statusCode) {
    return statusCode / 100 == 3;
  }
}
