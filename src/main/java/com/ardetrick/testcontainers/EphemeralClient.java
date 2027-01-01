package com.ardetrick.testcontainers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A client a flow registered for itself because the user supplied none.
 *
 * @param id the generated client identifier
 * @param secret the generated secret, or {@code null} for a public client
 * @param settings the registration, without the generated credentials
 */
record EphemeralClient(String id, String secret, Map<String, Object> settings) {

  /**
   * Returns {@code current} if it was registered with the same settings, otherwise registers a new
   * client. A flow can therefore be reconfigured between executions without its requests being
   * checked against an outdated registration.
   *
   * @param current the client from the previous execution, or {@code null}
   */
  static EphemeralClient reuseOrRegister(
      EphemeralClient current, AdminClient admin, Map<String, Object> settings) {
    if (current != null && current.settings().equals(settings)) {
      return current;
    }
    String id = "tc-" + UUID.randomUUID();
    String secret =
        "none".equals(settings.get("token_endpoint_auth_method"))
            ? null
            : UUID.randomUUID().toString();
    Map<String, Object> registration = new LinkedHashMap<>(settings);
    registration.put("client_id", id);
    if (secret != null) {
      registration.put("client_secret", secret);
    }
    admin.createClient(registration);
    return new EphemeralClient(id, secret, settings);
  }
}
