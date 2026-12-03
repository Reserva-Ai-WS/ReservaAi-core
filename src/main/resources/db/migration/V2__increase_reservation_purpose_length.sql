-- A finalidade da reserva aceita até 500 caracteres (antes a coluna tinha 255).
ALTER TABLE reservation ALTER COLUMN purpose TYPE VARCHAR(500);
