ALTER TABLE payment_transaction
    ADD COLUMN callback_received_at DATETIME(6) NULL,
    ADD COLUMN provider_reported_status VARCHAR(100) NULL;