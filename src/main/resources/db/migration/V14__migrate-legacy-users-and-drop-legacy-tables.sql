ALTER TABLE usuarios ADD COLUMN telefone VARCHAR(30);
ALTER TABLE usuarios ADD COLUMN cpf VARCHAR(33);

UPDATE usuarios u
SET telefone = COALESCE(u.telefone, NULLIF(TRIM(b.telefone), '')),
    cpf = COALESCE(u.cpf, NULLIF(TRIM(b.cpf), ''))
FROM barbeiros b
WHERE b.usuario_id = u.id;

UPDATE usuarios u
SET telefone = COALESCE(u.telefone, NULLIF(TRIM(c.telefone), ''))
FROM clientes c
WHERE c.usuario_id = u.id;

ALTER TABLE usuarios ADD CONSTRAINT uk_usuarios_cpf UNIQUE (cpf);

ALTER TABLE agendamentos DROP CONSTRAINT fk_barbeiro_agendamento;
ALTER TABLE agendamentos DROP CONSTRAINT fk_cliente_agendamento;

UPDATE agendamentos a
SET id_barbeiro = b.usuario_id
FROM barbeiros b
WHERE a.id_barbeiro = b.id;

UPDATE agendamentos a
SET id_cliente = c.usuario_id
FROM clientes c
WHERE a.id_cliente = c.id;

ALTER TABLE agendamentos ALTER COLUMN id_barbeiro DROP DEFAULT;
ALTER TABLE agendamentos ALTER COLUMN id_cliente DROP DEFAULT;

ALTER TABLE agendamentos
    ADD CONSTRAINT fk_agendamentos_barbeiro_usuario FOREIGN KEY (id_barbeiro) REFERENCES usuarios(id);

ALTER TABLE agendamentos
    ADD CONSTRAINT fk_agendamentos_cliente_usuario FOREIGN KEY (id_cliente) REFERENCES usuarios(id);

DROP TABLE admin;
DROP TABLE barbeiros;
DROP TABLE clientes;
