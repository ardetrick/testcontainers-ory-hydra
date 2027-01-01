package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A flow object can be reconfigured and executed again, with or without a supplied client. */
public class OryHydraContainerFlowReuseTest {

  private static final OryHydraContainer HYDRA = OryHydraContainer.builder().build();

  @BeforeAll
  static void start() {
    HYDRA.start();
  }

  @AfterAll
  static void stop() {
    HYDRA.stop();
  }

  @Test
  public void authorizationCodeFlowPicksUpChangedScopes() {
    var flow = HYDRA.authorizationCodeFlow().scopes("openid");
    assertToken(flow.execute());

    assertThat(assertToken(flow.scopes("openid", "email").execute()).scope())
        .isEqualTo("openid email");
  }

  @Test
  public void authorizationCodeFlowPicksUpChangedRedirectUri() {
    var flow = HYDRA.authorizationCodeFlow();
    assertToken(flow.execute());

    assertToken(flow.redirectUri("http://localhost/other-callback").execute());
  }

  @Test
  public void authorizationCodeFlowPicksUpChangedAudience() {
    var flow = HYDRA.authorizationCodeFlow();
    assertToken(flow.execute());

    var token = assertToken(flow.audience("https://api.example").execute());

    assertThat(HYDRA.introspect(token.accessToken()).raw())
        .containsEntry("aud", List.of("https://api.example"));
  }

  @Test
  public void authorizationCodeFlowCanSwitchBetweenConfidentialAndPublicClient() {
    var flow = HYDRA.authorizationCodeFlow().scopes("openid", "offline_access");
    assertToken(flow.execute());

    var publicToken = assertToken(flow.publicClient(true).execute());
    assertToken(flow.refresh(publicToken.refreshToken()));

    var confidentialToken = assertToken(flow.publicClient(false).execute());
    assertToken(flow.refresh(confidentialToken.refreshToken()));
  }

  @Test
  public void unchangedRegistrationKeepsTheSameEphemeralClient() {
    var flow = HYDRA.authorizationCodeFlow();
    var first = assertToken(flow.execute());
    var second = assertToken(flow.subject("someone-else").usePkce(true).execute());

    assertThat(clientIdOf(second)).isEqualTo(clientIdOf(first));
  }

  @Test
  public void refreshUsesTheClientFromTheMostRecentExecute() {
    var flow = HYDRA.authorizationCodeFlow().scopes("openid", "offline_access");
    assertToken(flow.execute());
    var token = assertToken(flow.scopes("openid", "offline_access", "email").execute());

    var executedClientId = clientIdOf(token);

    // Reconfiguring without executing must not affect the client used to refresh.
    flow.scopes("openid").publicClient(true);

    var refreshed = assertToken(flow.refresh(token.refreshToken()));
    assertThat(clientIdOf(refreshed)).isEqualTo(executedClientId);
  }

  @Test
  public void suppliedClientReplacesEphemeralClientAndRefreshesWithoutExecute() {
    HYDRA.createOrReplaceClient(
        Map.of(
            "client_id",
            "reuse-app",
            "client_secret",
            "reuse-secret",
            "grant_types",
            List.of("authorization_code", "refresh_token"),
            "response_types",
            List.of("code"),
            "redirect_uris",
            List.of("http://localhost/callback"),
            "scope",
            "openid offline_access"));
    var flow = HYDRA.authorizationCodeFlow().scopes("openid", "offline_access");
    assertToken(flow.execute());

    var token = assertToken(flow.clientId("reuse-app").clientSecret("reuse-secret").execute());
    assertThat(clientIdOf(token)).isEqualTo("reuse-app");

    var otherFlow =
        HYDRA.authorizationCodeFlow().clientId("reuse-app").clientSecret("reuse-secret");
    var refreshed = assertToken(otherFlow.refresh(token.refreshToken()));

    // Credentials supplied after an execution take precedence over the client it ran as.
    var executedFlow = HYDRA.authorizationCodeFlow();
    assertToken(executedFlow.execute());
    executedFlow.clientId("reuse-app").clientSecret("reuse-secret");
    assertToken(executedFlow.refresh(refreshed.refreshToken()));
  }

  @Test
  public void clientCredentialsFlowPicksUpChangedScopes() {
    var flow = HYDRA.clientCredentialsFlow().scopes("read");
    var first = assertToken(flow.execute());
    var repeated = assertToken(flow.execute());
    assertThat(clientIdOf(repeated)).isEqualTo(clientIdOf(first));

    assertThat(assertToken(flow.scopes("read", "write").execute()).scope()).isEqualTo("read write");
  }

  private static FlowResult.TokenResponse assertToken(FlowResult result) {
    assertThat(result).isInstanceOf(FlowResult.TokenResponse.class);
    return (FlowResult.TokenResponse) result;
  }

  private static String clientIdOf(FlowResult.TokenResponse token) {
    return HYDRA.introspect(token.accessToken()).clientId();
  }
}
