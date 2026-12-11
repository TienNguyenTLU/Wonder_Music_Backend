ALTER TABLE songs
    ADD COLUMN IF NOT EXISTS audio_public_id varchar(1000),
    ADD COLUMN IF NOT EXISTS cover_public_id varchar(1000);
