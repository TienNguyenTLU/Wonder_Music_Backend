ALTER TABLE admin_banners
    ADD COLUMN IF NOT EXISTS eyebrow varchar(120),
    ADD COLUMN IF NOT EXISTS description text,
    ADD COLUMN IF NOT EXISTS button_label varchar(80);

ALTER TABLE theme_colors
    ADD COLUMN IF NOT EXISTS color_key varchar(20);

UPDATE theme_colors
SET color_key = 'PRIMARY', name = 'Primary', hex = '#F16B42'
WHERE name = 'Brand orange' AND color_key IS NULL;

UPDATE theme_colors
SET color_key = 'BACKGROUND', name = 'Background', hex = '#0B0908'
WHERE name = 'Midnight' AND color_key IS NULL;

UPDATE theme_colors
SET color_key = 'SURFACE', name = 'Surface', hex = '#17120F'
WHERE name = 'Canvas' AND color_key IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_theme_colors_color_key
    ON theme_colors(color_key);

INSERT INTO theme_colors (name, color_key, hex)
VALUES ('Primary', 'PRIMARY', '#F16B42'),
       ('Background', 'BACKGROUND', '#0B0908'),
       ('Surface', 'SURFACE', '#17120F')
ON CONFLICT (color_key) DO NOTHING;

CREATE INDEX IF NOT EXISTS idx_notifications_user_created
    ON notifications(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_user_unread
    ON notifications(user_id, is_read)
    WHERE is_read = false;
