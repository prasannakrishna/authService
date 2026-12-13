package com.bhagwat.auth.authService.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestTemplate;
@Configuration
public class RestTemplateConfig {
    /**
     * Calls to userService carry this service's own token (Keycloak client credentials; userService refuses calls without one when it enforces tokens).
     * Only those calls: the same RestTemplate also talks to Keycloak, with its own Authorization header.
     */
    @Bean
    public RestTemplate restTemplate(@Value("${userservice.base-url:http://localhost:8087}") String userServiceBaseUrl,
                                     @Value("${commart.service-auth.token-url:http://localhost:8181/realms/scm/protocol/openid-connect/token}") String tokenUrl,
                                     @Value("${commart.service-auth.client-id:}") String clientId,
                                     @Value("${commart.service-auth.client-secret:}") String clientSecret) {
        ServiceTokenSource tokens = new ServiceTokenSource(tokenUrl, clientId, clientSecret);
        RestTemplate rt = new RestTemplate();
        rt.getInterceptors().add((request, body, execution) -> {
            if (request.getURI().toString().startsWith(userServiceBaseUrl) && !request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                String t = tokens.token();
                if (t != null) request.getHeaders().setBearerAuth(t);
            }
            return execution.execute(request, body);
        });
        return rt;
    }
}
