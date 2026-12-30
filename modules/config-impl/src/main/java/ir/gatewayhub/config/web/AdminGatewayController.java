package ir.gatewayhub.config.web;

import ir.gatewayhub.config.gateway.GatewayService;
import ir.gatewayhub.config.token.IssuedToken;
import ir.gatewayhub.config.token.TokenService;
import ir.gatewayhub.config.token.TokenSummary;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/v1/gateways")
public class AdminGatewayController {
    private final GatewayService gatewayService;
    private final TokenService tokenService;

    public AdminGatewayController(GatewayService gatewayService, TokenService tokenService) {
        this.gatewayService = gatewayService;
        this.tokenService = tokenService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(@Valid @RequestBody CreateGatewayRequest request) {
        Long id = gatewayService.create(request.name(), request.domain(), request.defaultCurrency());

        return Map.of("id", id);
    }

    @PostMapping("/{gatewayId}/tokens")
    public ResponseEntity<IssuedToken> issue(@PathVariable Long gatewayId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noCache())
                .body(tokenService.issue(gatewayId));
    }

    @DeleteMapping("/{gatewayId}/tokens/{tokenId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long gatewayId,@PathVariable Long tokenId) {
        tokenService.revoke(gatewayId, tokenId);
    }

    @GetMapping("{gatewayId}/tokens")
    public List<TokenSummary> fetchGatewayTokens(@PathVariable Long gatewayId) {
        return tokenService.list(gatewayId);
    }
}
