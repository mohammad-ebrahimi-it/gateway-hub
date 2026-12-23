package ir.gatewayhub.payment.transaction;


import org.springframework.data.repository.Repository;

import java.util.List;

public interface PaymentEventRepository extends Repository<PaymentEvent, Long> {
    PaymentEvent save(PaymentEvent event);

    List<PaymentEvent> findByTransactionIdOrderByIdAsc(Long transactionId);


}
