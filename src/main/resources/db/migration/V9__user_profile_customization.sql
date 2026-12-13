ALTER TABLE users
    ADD COLUMN IF NOT EXISTS profile_background_url varchar(500),
    ADD COLUMN IF NOT EXISTS bio text;
