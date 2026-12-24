CREATE TABLE http_log
(
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    transaction_id BIGINT        NULL,
    attempt_id     BIGINT        NULL,
    call_id        VARCHAR(36)   NOT NULL,
    direction      VARCHAR(10)   NOT NULL,
    phase          VARCHAR(10)   NOT NULL,
    operation      VARCHAR(30)   NOT NULL,
    provider_code  VARCHAR(30)   NULL,
    duration_ms    BIGINT        NULL,
    body           VARCHAR(2000) NULL,
    created_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id, created_at),
    KEY ix_http_log_transaction (transaction_id, id)
)
    PARTITION BY RANGE COLUMNS (created_at) (
        PARTITION p202612 VALUES LESS THAN ('2027-01-01'),
        PARTITION p202701 VALUES LESS THAN ('2027-02-01'),
        PARTITION p202702 VALUES LESS THAN ('2027-03-01'),
        PARTITION p_future VALUES LESS THAN (MAXVALUE)
    );