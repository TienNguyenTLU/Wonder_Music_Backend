ALTER TABLE songs ADD COLUMN IF NOT EXISTS release_date date;
UPDATE songs SET release_date = created_at::date WHERE release_date IS NULL;
ALTER TABLE songs ALTER COLUMN release_date SET DEFAULT CURRENT_DATE;

ALTER TABLE albums ADD COLUMN IF NOT EXISTS release_date date;
UPDATE albums
SET release_date = COALESCE(released_at::date, created_at::date)
WHERE release_date IS NULL;

CREATE INDEX IF NOT EXISTS ix_songs_public_release_date
    ON songs(release_date DESC, created_at DESC)
    WHERE status = 'ACTIVE' AND is_public = true AND deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS ix_albums_artist_release_date
    ON albums(artist_id, release_date DESC, created_at DESC);
