CREATE TABLE payment_event
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    transaction_id BIGINT       NOT NULL,
    attempt_id     BIGINT       NULL,
    event_type     VARCHAR(40)  NOT NULL,
    from_status    VARCHAR(20)  NULL,
    to_status      VARCHAR(20)  NULL,
    detail         VARCHAR(255) NULL,
    created_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id, created_at),
    KEY ix_event_transaction (transaction_id, id)
)
    PARTITION BY RANGE COLUMNS (created_at) (
        PARTITION p202612 VALUES LESS THAN ('2027-01-01'),
        PARTITION p202701 VALUES LESS THAN ('2027-02-01'),
        PARTITION p202702 VALUES LESS THAN ('2027-03-01'),
        PARTITION p_future VALUES LESS THAN (MAXVALUE)
    );