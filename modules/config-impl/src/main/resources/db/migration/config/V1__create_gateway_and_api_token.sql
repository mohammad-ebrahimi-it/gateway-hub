CREATE TABLE gateway
(
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    domain           VARCHAR(253) NOT NULL,
    default_currency VARCHAR(3)   NOT NULL,
    status           VARCHAR(20),
    created_at       DATETIME(6) NOT NULL,
    version          BIGINT       NOT NULL
);

CREATE TABLE api_token
(
    id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    gateway_id   BIGINT      NOT NULL,
    token_hash   VARCHAR(64) NOT NULL,
    token_prefix VARCHAR(16) NOT NULL,
    expires_at   DATETIME(6) NULL,
    revoked_at   DATETIME(6) NULL,
    last_used_at DATETIME(6) NULL,
    created_at   DATETIME(6) NOT NULL,
    CONSTRAINT uq_api_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_api_token_gateway FOREIGN KEY (gateway_id) REFERENCES gateway (id)
);