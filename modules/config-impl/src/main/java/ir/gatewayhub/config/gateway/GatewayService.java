package ir.gatewayhub.config.gateway;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class GatewayService {
    private final GatewayRepository gateways;
    private final Clock clock;

    public GatewayService(GatewayRepository gateways, Clock clock) {
        this.gateways = gateways;
        this.clock = clock;
    }

    @Transactional
    public Long create(String name, String domain, Currency currency) {
        Gateway gateway = Gateway.create(name, domain, currency, clock.instant());

        return gateways.save(gateway).getId();
    }
}
