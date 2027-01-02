DELETE FROM barbearia_horarios a
USING barbearia_horarios b
WHERE a.id < b.id
  AND a.barbearia_id = b.barbearia_id
  AND a.dia_semana = b.dia_semana;

ALTER TABLE barbearia_horarios
    ADD CONSTRAINT uk_barbearia_horarios_barbearia_dia UNIQUE (barbearia_id, dia_semana);
