package ir.gatewayhub.payment.gatewayauth;

import ir.gatewayhub.config.api.AuthenticatedGateway;
import ir.gatewayhub.config.api.GatewayAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

public class GatewayAuthFilter extends OncePerRequestFilter {

    public static final String GATEWAY_ID = "gatewayId";
    public static final String DEFAULT_CURRENCY = "defaultCurrency";
    private static final Logger log = LoggerFactory.getLogger(GatewayAuthFilter.class);

    private final GatewayAuthenticator authenticator;

    public GatewayAuthFilter(GatewayAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            reject(response, 401, "INVALID_TOKEN");
            return;
        }

        Optional<AuthenticatedGateway> gateway = Optional.empty();

        try {
            gateway = authenticator.authenticate(header.substring(7));
        } catch (GatewayAuthUnavailableException exception) {
            log.warn("could not authentication gateway");
            reject(response, 503, "AUTH_UNAVAILABLE");
            return;
        }

        if (gateway.isEmpty()) {
            reject(response, 401, "INVALID_TOKEN");
            return;
        }

        request.setAttribute(DEFAULT_CURRENCY, gateway.get().defaultCurrency());
        request.setAttribute(GATEWAY_ID, gateway.get().gatewayId());

        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code + "\"}");
    }
}
