-- FR-5: the first Admin comes from a seed script, never from sign-up.
INSERT INTO users (id, name, email, password_hash, role)
VALUES (gen_random_uuid(), 'Admin', '${adminEmail}', '${adminPasswordHash}', 'ADMIN');
