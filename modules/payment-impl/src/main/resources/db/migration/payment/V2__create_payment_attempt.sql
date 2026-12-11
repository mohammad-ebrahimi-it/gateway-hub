CREATE TABLE payment_attempt
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    transaction_id BIGINT      NOT NULL,
    seq            INT         NOT NULL,
    provider_code  VARCHAR(30) NOT NULL,
    status         VARCHAR(20) NOT NULL,
    provider_ref   VARCHAR(255) NULL,
    failure_type   VARCHAR(100) NULL,
    duration_ms    BIGINT NULL,
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_transaction_seq (transaction_id, seq),
    CONSTRAINT fk_attempt_transaction
        FOREIGN KEY (transaction_id) REFERENCES payment_transaction (id)
);