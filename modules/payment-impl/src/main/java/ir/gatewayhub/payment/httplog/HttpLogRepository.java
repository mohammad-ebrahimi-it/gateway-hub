package ir.gatewayhub.payment.httplog;

import org.springframework.data.repository.Repository;

import java.util.List;

public interface HttpLogRepository extends Repository<HttpLog, Long> {
    HttpLog save(HttpLog log);

    List<HttpLog> findByTransactionIdOrderByIdAsc(Long transactionId);
}
