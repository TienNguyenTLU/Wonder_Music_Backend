ALTER TABLE songs
    ADD COLUMN IF NOT EXISTS is_public boolean NOT NULL DEFAULT true,
    ADD COLUMN IF NOT EXISTS moderation_reason varchar(40);

CREATE INDEX IF NOT EXISTS idx_songs_public_active_created
    ON songs (created_at DESC)
    WHERE status = 'ACTIVE' AND is_public = true AND deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_songs_pending_review
    ON songs (created_at ASC)
    WHERE status = 'PENDING' AND deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_reports_song_moderation
    ON reports (status, created_at DESC)
    WHERE target_type = 'SONG';

ALTER TABLE reports ADD COLUMN IF NOT EXISTS resolution_note text;
