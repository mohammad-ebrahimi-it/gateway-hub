ALTER TABLE payment_transaction
    ADD COLUMN inquiry_count INT NOT NULL DEFAULT 0,
    ADD COLUMN next_inquiry_at DATETIME(6) NULL;

CREATE INDEX ix_payment_transaction_status_inquiry ON payment_transaction (status, next_inquiry_at);