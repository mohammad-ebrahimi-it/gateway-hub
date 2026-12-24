package ir.gatewayhub.payment.httplog;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class HttpLogWriter {
    private final HttpLogRepository repository;

    HttpLogWriter(HttpLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void write(HttpLog log) {
        repository.save(log);
    }
}
