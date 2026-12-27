CREATE TABLE barbearias (
    id UUID PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    cnpj VARCHAR(20),
    logo_url VARCHAR(500),
    telefone VARCHAR(30),
    email_contato VARCHAR(150),
    cep VARCHAR(20),
    estado VARCHAR(50),
    timezone VARCHAR(100),
    tempo_antecedencia_cancelamento INTEGER,
    intervalo_slot_min INTEGER,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE barbearia_horarios (
    id BIGSERIAL PRIMARY KEY,
    barbearia_id UUID NOT NULL,
    dia_semana VARCHAR(20) NOT NULL,
    hora_abertura TIME,
    hora_fechamento TIME,
    fechado BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_barbearia_horarios_barbearia FOREIGN KEY (barbearia_id) REFERENCES barbearias(id)
);

CREATE TABLE barbearia_usuarios (
    id UUID PRIMARY KEY,
    barbearia_id UUID NOT NULL,
    usuario_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_barbearia_usuarios_barbearia FOREIGN KEY (barbearia_id) REFERENCES barbearias(id),
    CONSTRAINT fk_barbearia_usuarios_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    CONSTRAINT uk_barbearia_usuarios_barbearia_usuario UNIQUE (barbearia_id, usuario_id)
);

CREATE TABLE barbersync_admin (
    id UUID PRIMARY KEY,
    bs_role VARCHAR(20) NOT NULL,
    usuario_id BIGINT NOT NULL,

    CONSTRAINT uk_barbersync_admin_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_barbersync_admin_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

INSERT INTO barbersync_admin (id, bs_role, usuario_id)
SELECT gen_random_uuid(), 'USER', u.id
FROM usuarios u
WHERE NOT EXISTS (
    SELECT 1 FROM barbersync_admin ba WHERE ba.usuario_id = u.id
);

ALTER TABLE usuarios DROP COLUMN role;

ALTER TABLE servicos ADD COLUMN barbearia_id UUID;
ALTER TABLE servicos ADD CONSTRAINT fk_servicos_barbearia FOREIGN KEY (barbearia_id) REFERENCES barbearias(id);

ALTER TABLE agendamentos ADD COLUMN barbearia_id UUID;
ALTER TABLE agendamentos ADD CONSTRAINT fk_agendamentos_barbearia FOREIGN KEY (barbearia_id) REFERENCES barbearias(id);
