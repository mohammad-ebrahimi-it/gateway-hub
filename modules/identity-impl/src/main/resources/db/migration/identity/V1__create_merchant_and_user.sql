CREATE TABLE merchant
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE user_app
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    merchant_id   BIGINT NULL,
    email         VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    created_at    DATETIME(6) NOT NULL,
    version       BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT fk_app_user_merchant FOREIGN KEY (merchant_id) REFERENCES merchant (id),
    CONSTRAINT ck_app_user_merchant_role
        CHECK ( role not in ('MERCHANT_OWNER', 'MERCHANT_STAFF') OR merchant_id IS NOT NULL )
);