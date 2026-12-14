-- Fake seed data for local development.
-- spring.sql.init.mode=always runs this script on every startup, so all inserts are idempotent
-- (ON CONFLICT DO NOTHING) and IDs are left to the IDENTITY sequence to keep it in sync.

INSERT INTO accounts (name, email, role) VALUES
    ('Alice Johnson',   'alice.johnson@example.com',   'ADMIN'),
    ('Bob Smith',       'bob.smith@example.com',       'USER'),
    ('Carol Williams',  'carol.williams@example.com',  'USER'),
    ('David Brown',     'david.brown@example.com',     'MANAGER'),
    ('Emma Davis',      'emma.davis@example.com',      'USER'),
    ('Frank Miller',    'frank.miller@example.com',    'GUEST'),
    ('Grace Wilson',    'grace.wilson@example.com',    'MANAGER'),
    ('Henry Moore',     'henry.moore@example.com',     'USER'),
    ('Irene Taylor',    'irene.taylor@example.com',    'GUEST'),
    ('Jack Anderson',   'jack.anderson@example.com',   'USER')
ON CONFLICT (name, email) DO NOTHING;

-- Three logins per account, seeded only while the table is empty (login_history has no natural key).
INSERT INTO login_history (account_id, url, logged_at)
SELECT a.id, 'https://example.com/login', now() - make_interval(days => n.day)
FROM accounts a
CROSS JOIN generate_series(1, 3) AS n(day)
WHERE NOT EXISTS (SELECT 1 FROM login_history);
