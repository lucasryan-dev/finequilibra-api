CREATE TABLE token_recuperacao_senha (
                                         id          BIGSERIAL PRIMARY KEY,
                                         usuario_id  BIGINT       NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
                                         token_hash  VARCHAR(64)  NOT NULL UNIQUE,
                                         expira_em   TIMESTAMPTZ  NOT NULL,
                                         usado       BOOLEAN      NOT NULL DEFAULT FALSE,
                                         criado_em   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);