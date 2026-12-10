CREATE TABLE beneficiaries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    beneficiary_account_id BIGINT NOT NULL,
    nickname VARCHAR(100) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_beneficiaries_pair UNIQUE (user_id, beneficiary_account_id),
    CONSTRAINT fk_beneficiaries_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_beneficiaries_account FOREIGN KEY (beneficiary_account_id) REFERENCES accounts(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
