-- liquibase formatted sql
-- changeset team:1

-- ==========================================
-- 1. CREATE TABLES (THE SCHEMA)
-- ==========================================

CREATE TABLE governate (
                           governate_id INT PRIMARY KEY,
                           governate_name VARCHAR(255) NOT NULL
);


CREATE TABLE area (
                        area_id BIGSERIAL PRIMARY KEY,
                        area_name VARCHAR(100) NOT NULL,
                        governate_id INT NOT NULL REFERENCES governate(governate_id),
                        UNIQUE (governate_id, area_name)
);

CREATE TABLE users (
                       user_id BIGSERIAL PRIMARY KEY,
                       firebase_uid VARCHAR(128) NOT NULL UNIQUE,
                       username VARCHAR(255) NOT NULL,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       role VARCHAR(50) NOT NULL,
                       profile_pic VARCHAR(255),
                       phone_number VARCHAR(50)
);

CREATE TABLE admin (
                       user_id INT PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE lister (
                        user_id INT PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE,
                        gov_id_image VARCHAR(255),
                        count_flags INT DEFAULT 0,
                        gestures_images TEXT[]
);

CREATE TABLE seeker (
                        user_id INT PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE,
                        count_flags INT DEFAULT 0,
                        lifestyle_habits TEXT[]
);

CREATE TABLE listing (
                         list_id BIGSERIAL PRIMARY KEY,
                         title VARCHAR(255) NOT NULL,
                         longitude NUMERIC(9,6) NOT NULL,
                         latitude NUMERIC(9,6) NOT NULL,
                         rental_terms TEXT,
                         address_details VARCHAR(255),
                         list_user_id INT NOT NULL REFERENCES lister(user_id) ON DELETE CASCADE,
                         count_flags INT DEFAULT 0,
                         area_id INT REFERENCES area(area_id),
                         price NUMERIC(10,2) NOT NULL DEFAULT 0,
                         capacity INT NOT NULL CHECK (capacity > 0),
                         beds INT,
                         available_spots INT NOT NULL CHECK (available_spots BETWEEN 0 AND capacity),
                         available_from DATE,
                         type VARCHAR(30) NOT NULL DEFAULT 'SHARED_ROOM'
                             CHECK (type IN ('SHARED_ROOM','PRIVATE_ROOM','APARTMENT')),
                         gender_restriction VARCHAR(10) NOT NULL DEFAULT 'ANY'
                             CHECK (gender_restriction IN ('MALE','FEMALE','ANY')),
                         status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                             CHECK (status IN ('APPROVED','PENDING','DECLINED'))
);

CREATE TABLE listing_media(
                        media_id BIGSERIAL PRIMARY KEY,
                        list_id INT NOT NULL REFERENCES listing(list_id) ON DELETE CASCADE,
                        resource_type VARCHAR(20) NOT NULL,
                        public_id TEXT NOT NULL UNIQUE,
                        format VARCHAR(20),
                        size_bytes BIGINT,
                        position SMALLINT NOT NULL DEFAULT 0,
                        is_cover BOOLEAN NOT NULL DEFAULT FALSE,
                        created_at TIMESTAMP NOT NULL DEFAULT now()
);


-- ==========================================
-- 2. INSERT DATA (THE SEED)
-- ==========================================

INSERT INTO governate (governate_id, governate_name) VALUES
                                                         (1, 'Alexandria'), (2, 'Cairo'), (3, 'Giza'), (4, 'Qalyubia'),
                                                         (5, 'Port Said'), (6, 'Suez'), (7, 'Gharbia'), (8, 'Dakahlia'),
                                                         (9, 'Ismailia'), (10, 'Asyut'), (11, 'Faiyum'), (12, 'Minya'),
                                                         (13, 'Aswan'), (14, 'Sharqia'), (15, 'Beni Suef'), (16, 'Damietta'),
                                                         (17, 'Kafr El Sheikh'), (18, 'Matrouh'), (19, 'Luxor'), (20, 'Qena'),
                                                         (21, 'North Sinai'), (22, 'Sohag'), (23, 'Red Sea'), (24, 'South Sinai'),
                                                         (25, 'New Valley'), (26, 'Monufia'), (27, 'Beheira')
ON CONFLICT (governate_id) DO NOTHING;

INSERT INTO area (area_name, governate_id) VALUES
    ('Camp Caesar', 1), ('Smouha', 1), ('Sidi Gaber', 1), ('Miami', 1),
    ('Nasr City', 2), ('Maadi', 2), ('Heliopolis', 2);

INSERT INTO users (user_id, firebase_uid, username, email, role, profile_pic, phone_number) VALUES
                                                                                                (1, 'firebase_uid_admin_1', 'sys_admin', 'admin@rommies.com', 'ADMIN', 'https://rommies.app/pics/admin.jpg', '+201111111111'),
                                                                                                (2, 'firebase_uid_lister_2', 'philopater_lister', 'host@rommies.com', 'LISTER', 'https://rommies.app/pics/user2.jpg', '+201147608699'),
                                                                                                (3, 'firebase_uid_seeker_3', 'student_seeker', 'student@rommies.com', 'SEEKER', 'https://rommies.app/pics/user3.jpg', '+201000000000'),
                                                                                                (4, '6UdmzuemrkQxoPInAJ2YIyqkiIc2', 'sobhyantoine', 'sobhyantoine@gmail.com', 'LISTER', 'https://rommies.app/pics/user4.jpg', '+201200000000')
ON CONFLICT (user_id) DO NOTHING;
SELECT setval(pg_get_serial_sequence('users', 'user_id'),
              (SELECT MAX(user_id) FROM users));

INSERT INTO admin (user_id) VALUES
    (1)
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO lister (user_id, gov_id_image, count_flags, gestures_images) VALUES
    (2, 'https://rommies.app/docs/govid_123.jpg', 0, ARRAY['https://rommies.app/docs/gesture1.jpg', 'https://rommies.app/docs/gesture2.jpg']),
    (4, 'https://rommies.app/docs/govid_4.jpg', 0, ARRAY['https://rommies.app/docs/gesture1.jpg'])
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO seeker (user_id, count_flags, lifestyle_habits) VALUES
    (3, 0, ARRAY['Non-smoker', 'Early bird', 'Quiet studying'])
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO listing (
    list_id, title, longitude, latitude, rental_terms, address_details, list_user_id,
    available_spots, count_flags, area_id, price, capacity, beds, available_from, type,
    gender_restriction, status
) VALUES
(1, 'Shared room near Engineering Faculty', 29.9187, 31.2001,
    'Minimum stay 6 months. One month deposit. Utilities included. No smoking.',
    'Camp Caesar, 3 Blocks from Engineering Faculty',
    2, 2, 0, 1, 2500, 2, 2, '2026-12-01', 'SHARED_ROOM', 'ANY', 'APPROVED'),
(2, 'Private room in Smouha', 29.9400, 31.2150,
    'Minimum stay 3 months. Quiet hours after 10 pm.',
    'Smouha, second floor, near the tram',
    2, 1, 0, 2, 3800, 1, 1, '2026-12-15', 'PRIVATE_ROOM', 'FEMALE', 'APPROVED'),
(3, 'Full apartment in Nasr City', 31.3300, 30.0561,
    'Yearly contract. Two months deposit.',
    'Nasr City, near the metro',
    2, 0, 0, 5, 6500, 3, 3, '2027-01-01', 'APARTMENT', 'MALE', 'APPROVED')
ON CONFLICT (list_id) DO NOTHING;
SELECT setval(pg_get_serial_sequence('listing', 'list_id'),
              (SELECT MAX(list_id) FROM listing));

INSERT INTO listing_media (list_id, resource_type, public_id, format, position, is_cover) VALUES
    (1, 'image', 'listings/1/cover', 'jpg', 0, TRUE),
    (2, 'image', 'listings/2/cover', 'jpg', 0, TRUE),
    (3, 'image', 'listings/3/cover', 'jpg', 0, TRUE);

-- changeset team:2
SELECT setval(
    pg_get_serial_sequence('users', 'user_id'),
    COALESCE((SELECT MAX(user_id) FROM users), 1),
    EXISTS (SELECT 1 FROM users)
);

-- changeset team:3
CREATE TABLE IF NOT EXISTS habits (
    habit_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT NOT NULL);

CREATE TABLE IF NOT EXISTS user_habits (
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    habit_id INT NOT NULL REFERENCES habits(habit_id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, habit_id)
);

CREATE TABLE IF NOT EXISTS categories (
    category_id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS habit_categories (
    category_id INT NOT NULL REFERENCES categories(category_id) ON DELETE CASCADE,
    habit_id INT NOT NULL REFERENCES habits(habit_id) ON DELETE CASCADE,
    PRIMARY KEY (category_id, habit_id)
);


INSERT INTO categories (name) VALUES
    ('personal'),
    ('religious')
ON CONFLICT (name) DO NOTHING;

INSERT INTO habits (name, description) VALUES
    ('Early Bird', 'Prefers waking up early in the morning'),
    ('Night Owl', 'Stays active late into the night'),
    ('Non-smoker', 'Does not smoke indoors or outdoors'),
    ('Quiet Studying', 'Prefers a quiet environment for studying and working'),
    ('Clean & Organized', 'Consistently keeps common areas tidy and clean'),
    ('Pet Friendly', 'Loves animals and comfortable living with pets'),
    ('Daily Prayers', 'Practices daily prayers and quiet reflection'),
    ('Halal / Kosher Food', 'Follows religious dietary restrictions'),
    ('Quiet Hours for Worship', 'Respects quiet times during prayer/worship'),
    ('Fasting Observer', 'Observes religious fasting traditions')
ON CONFLICT (name) DO NOTHING;

INSERT INTO habit_categories (category_id, habit_id)
SELECT c.category_id, h.habit_id
FROM habits h
JOIN categories c ON c.name = CASE
    WHEN h.name IN (
        'Early Bird',
        'Night Owl',
        'Non-smoker',
        'Quiet Studying',
        'Clean & Organized',
        'Pet Friendly'
    ) THEN 'personal'
    WHEN h.name IN (
        'Daily Prayers',
        'Halal / Kosher Food',
        'Quiet Hours for Worship',
        'Fasting Observer'
    ) THEN 'religious'
END
ON CONFLICT (category_id, habit_id) DO NOTHING;


-- changeset team:4
CREATE TABLE IF NOT EXISTS booking_requests (
    request_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    list_id BIGINT NOT NULL REFERENCES listing(list_id) ON DELETE CASCADE,
    people_count INT NOT NULL CHECK (people_count > 0),
    end_date DATE NOT NULL,
    renewable BOOLEAN NOT NULL DEFAULT FALSE,
    requested_at TIMESTAMP NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_active_request_per_user_listing
    ON booking_requests (user_id, list_id)
    WHERE is_active = TRUE;
