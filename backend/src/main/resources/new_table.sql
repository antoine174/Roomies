CREATE TABLE listing_media(
    media_id INT PRIMARY KEY,
    list_id INT REFERENCES listing(list_id) ON DELETE CASCADE,
    type TEXT NOT NULL,
    object_key TEXT NOT NULL,
    thumbnail_key TEXT,
    mime_type TEXT,
    size_bytes BIGINT,
    position SMALLINT NOT NULL DEFAULT 0,
    is_cover BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
)