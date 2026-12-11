ALTER TABLE admin_banners
    ADD COLUMN IF NOT EXISTS image_fit varchar(20) NOT NULL DEFAULT 'cover',
    ADD COLUMN IF NOT EXISTS image_position varchar(20) NOT NULL DEFAULT 'center';
