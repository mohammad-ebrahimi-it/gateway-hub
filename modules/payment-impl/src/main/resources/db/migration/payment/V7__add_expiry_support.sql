ALTER TABLE payment_transaction
    ADD COLUMN redirected_at DATETIME(6) NULL;

UPDATE payment_transaction SET redirected_at = created_at where status = 'REDIRECTED';

CREATE INDEX ix_tx_status_expires ON payment_transaction (status, expires_at);
CREATE INDEX ix_tx_status_callback ON payment_transaction (status, callback_received_at);