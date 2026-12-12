-- Demo accounts for a development database initialized with script/schema.sql.
-- Demo-only login pairs. The admin account is for AdminApp.
-- Existing users are preserved if this script is run again.
-- demo_admin / DemoAdmin2026
-- demo_an    / DemoAn2026
-- demo_binh  / DemoBinh2026
-- demo_chi   / DemoChi2026
BEGIN;

INSERT INTO users (username, email, password_hash, full_name, system_role, registration_source)
VALUES
    ('demo_admin', 'demo_admin@example.test',
     '$2a$10$ox2m2PORaWddZelqZN05EenO53b37wPkdd4.9MqiQGt9wGeaJE2.u',
     'Quản trị Demo', 'ADMIN', 'INTERNAL'),
    ('demo_an', 'demo_an@example.test',
     '$2a$10$aVie9tZqfihuFpC6NNlN5u/kaOTXcMIkJ2LJ9F3dgGJAu2yMdbU/W',
     'Nguyễn Văn An', 'USER', 'SELF_REGISTERED'),
    ('demo_binh', 'demo_binh@example.test',
     '$2a$10$6q4wLgLaszw1ZNCiPxgtMO6a/hdUarCRA4VTkN9OsqrS2avyGySA.',
     'Trần Gia Bình', 'USER', 'SELF_REGISTERED'),
    ('demo_chi', 'demo_chi@example.test',
     '$2a$10$Tpj6TqaQgUvz7SxjiGdRuON/GqXAczlrcudU3AxDMOWnlOc5jX5rK',
     'Lê Mai Chi', 'USER', 'SELF_REGISTERED')
ON CONFLICT DO NOTHING;

COMMIT;
