-- ==========================================
-- 1. CREATE_TABLES (THE SCHEMA)
-- ==========================================

CREATE TABLE governate (
                           governate_id INT PRIMARY KEY,
                           governate_name VARCHAR(255) NOT NULL
);

CREATE TABLE location (
                          location_id INT PRIMARY KEY,
                          longitude VARCHAR(50),
                          latitude VARCHAR(50)
);

CREATE TABLE users (
                       user_id INT PRIMARY KEY,
                       username VARCHAR(255) NOT NULL,
                       password VARCHAR(255) NOT NULL,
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
                         list_id INT PRIMARY KEY,
                         image_url TEXT[],
                         location VARCHAR(255),
                         list_user_id INT REFERENCES lister(user_id) ON DELETE CASCADE,
                         available_spots INT,
                         count_flags INT DEFAULT 0,
                         location_id INT REFERENCES location(location_id),
                         governate_id INT REFERENCES governate(governate_id)
);

CREATE TABLE listing_media (
  media_id      BIGSERIAL PRIMARY KEY,
  listing_id    BIGINT NOT NULL REFERENCES listing(list_id) ON DELETE CASCADE,
  public_id     VARCHAR(255) NOT NULL UNIQUE,
  resource_type VARCHAR(10) NOT NULL CHECK (resource_type IN ('image','video')),
  format        VARCHAR(10),
  bytes         BIGINT,
  position      SMALLINT NOT NULL DEFAULT 0,
  is_cover      BOOLEAN NOT NULL DEFAULT FALSE,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_media_listing ON listing_media (listing_id, position);
CREATE UNIQUE INDEX one_cover_per_listing ON listing_media (listing_id) WHERE is_cover;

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

INSERT INTO location (location_id, longitude, latitude) VALUES
                                                            (1, '29.9187', '31.2001'),
                                                            (2, '31.2357', '30.0444')
ON CONFLICT (location_id) DO NOTHING;

INSERT INTO users (user_id, username, password, email, role, profile_pic, phone_number) VALUES
                                                                                            (1, 'sys_admin', '$2a$10$hashedAdminPass', 'admin@rommies.com', 'ADMIN', 'https://rommies.app/pics/admin.jpg', '+201111111111'),
                                                                                            (2, 'philopater_lister', '$2a$10$hashedListerPass', 'host@rommies.com', 'LISTER', 'https://rommies.app/pics/user2.jpg', '+201147608699'),
                                                                                            (3, 'student_seeker', '$2a$10$hashedSeekerPass', 'student@rommies.com', 'SEEKER', 'https://rommies.app/pics/user3.jpg', '+201000000000')
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO admin (user_id) VALUES
    (1)
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO lister (user_id, gov_id_image, count_flags, gestures_images) VALUES
    (2, 'https://rommies.app/docs/govid_123.jpg', 0, ARRAY['https://rommies.app/docs/gesture1.jpg', 'https://rommies.app/docs/gesture2.jpg'])
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO seeker (user_id, count_flags, lifestyle_habits) VALUES
    (3, 0, ARRAY['Non-smoker', 'Early bird', 'Quiet studying'])
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO listing (
    list_id, image_url, location, list_user_id, available_spots, count_flags, location_id, governate_id
) VALUES (
             1,
             ARRAY['https://rommies.app/listings/apt1_a.jpg', 'https://rommies.app/listings/apt1_b.jpg'],
             'Camp Caesar, 3 Blocks from Engineering Faculty',
             2, 2, 0, 1, 1
         )
ON CONFLICT (list_id) DO NOTHING;