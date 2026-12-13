package com.bhagwat.auth.authService.config;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
/**
 * The access token this service presents when it calls another Commart service's API: Keycloak's client-credentials grant for the service's own
 * client ({@code commart.service-auth.client-id} and {@code client-secret}, the secret from the environment or a secret store). Cached until shortly
 * before it expires. Not configured, or Keycloak not reachable: no token (the call then goes out without one and is refused by a service that
 * enforces tokens); the failure is logged, and tried again on the next call.
 */
public class ServiceTokenSource {
    private static final Logger log = LoggerFactory.getLogger(ServiceTokenSource.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String tokenUrl, clientId, clientSecret;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private String token;
    private Instant expiresAt = Instant.EPOCH;
    public ServiceTokenSource(String tokenUrl, String clientId, String clientSecret) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }
    public boolean configured() { return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank(); }
    /** @return a valid access token, or null when this service has no credentials or Keycloak cannot be reached */
    public synchronized String token() {
        if (!configured()) return null;
        if (token != null && Instant.now().isBefore(expiresAt.minusSeconds(30))) return token;
        try {
            String form = "grant_type=client_credentials&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                    + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(tokenUrl)).timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) throw new IllegalStateException("Keycloak answered " + r.statusCode());
            JsonNode n = JSON.readTree(r.body());
            token = n.path("access_token").asText(null);
            expiresAt = Instant.now().plusSeconds(Math.max(30, n.path("expires_in").asLong(60)));
            return token;
        } catch (Exception e) {
            log.warn("Service token for client {} not obtained: {}", clientId, e.getMessage());
            token = null;
            expiresAt = Instant.EPOCH;
            return null;
        }
    }
}
