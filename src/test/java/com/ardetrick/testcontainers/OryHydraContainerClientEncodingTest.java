package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Client IDs and secrets may contain characters that need encoding in a path, form or header. */
public class OryHydraContainerClientEncodingTest {

  private static final OryHydraContainer HYDRA = OryHydraContainer.builder().build();

  @BeforeAll
  static void start() {
    HYDRA.start();
  }

  @AfterAll
  static void stop() {
    HYDRA.stop();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "my app", "a/b", "a+b", "a%b", "a%2Fb", "a?b", "a#b", "a:b", "a&b=c", "é☃", ".", "..",
        "a/../b"
      })
  public void clientCanBeReplacedAndUsedInBothFlows(String clientId) {
    register(clientId, "original-secret", "client_secret_basic");
    var secret = "s3cret :+%&=/?#é " + clientId;
    register(clientId, secret, "client_secret_basic");

    var machineToken =
        HYDRA.clientCredentialsFlow().clientId(clientId).clientSecret(secret).execute();
    assertIssuedTo(clientId, machineToken);

    var flow =
        HYDRA
            .authorizationCodeFlow()
            .clientId(clientId)
            .clientSecret(secret)
            .scopes("openid", "offline_access");
    var userToken = flow.execute();
    assertIssuedTo(clientId, userToken);
    assertIssuedTo(clientId, flow.refresh(((FlowResult.TokenResponse) userToken).refreshToken()));

    // Public clients send client_id in the form body rather than in the Basic credentials.
    register(clientId, null, "none");
    assertIssuedTo(
        clientId, HYDRA.authorizationCodeFlow().clientId(clientId).publicClient(true).execute());
  }

  private static void register(String clientId, String secret, String authMethod) {
    HYDRA.createOrReplaceClient(
        client -> {
          client
              .clientId(clientId)
              .grantTypes("client_credentials", "authorization_code", "refresh_token")
              .responseTypes("code")
              .redirectUris("http://localhost/callback")
              .scope("openid", "offline_access")
              .tokenEndpointAuthMethod(authMethod);
          if (secret != null) {
            client.clientSecret(secret);
          }
        });
  }

  private static void assertIssuedTo(String clientId, FlowResult result) {
    assertThat(result).isInstanceOf(FlowResult.TokenResponse.class);
    var token = (FlowResult.TokenResponse) result;
    assertThat(HYDRA.introspect(token.accessToken()).clientId()).isEqualTo(clientId);
  }
}
