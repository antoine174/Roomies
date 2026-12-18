-- liquibase formatted sql
-- changeset team:16

INSERT INTO users (firebase_uid, username, email, role, is_verified, account_status, token_version)
VALUES (
    'J0gsnkci2odzpeSNYe1kbsCsTfW2',
    'antonyosmilad8',
    'antonyosmilad8@gmail.com',
    'ADMIN',
    TRUE,
    'ACTIVE',
    0
)
ON CONFLICT (email) DO UPDATE
SET role = 'ADMIN',
    is_verified = TRUE,
    account_status = 'ACTIVE';

INSERT INTO admin (user_id)
SELECT user_id
FROM users
WHERE email = 'antonyosmilad8@gmail.com'
ON CONFLICT (user_id) DO NOTHING;

SELECT setval(
    pg_get_serial_sequence('users', 'user_id'),
    COALESCE((SELECT MAX(user_id) FROM users), 1),
    EXISTS (SELECT 1 FROM users)
);
