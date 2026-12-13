-- Run manually after the Flyway migrations against a local/demo database.
-- Demo accounts share the temporary password: Wonder@Demo26
BEGIN;

CREATE TEMPORARY TABLE seed_artists (
    username varchar(255) PRIMARY KEY,
    email varchar(255) NOT NULL,
    display_name varchar(255) NOT NULL,
    artist_name varchar(150) NOT NULL,
    bio text NOT NULL,
    password_hash varchar(255) NOT NULL
) ON COMMIT DROP;

INSERT INTO seed_artists (username, email, display_name, artist_name, bio, password_hash) VALUES
    ('artist.mayan', 'artist.mayan@wondermusic.local', 'May An', 'May An', 'A Vietnamese indie pop singer-songwriter exploring quiet city nights.', '$2a$10$HAA.dgefvSiLuH.v2i6tfuwcOttdtrSVUWP.pjI/HagyFVD1VkUSi'),
    ('artist.novak', 'artist.novak@wondermusic.local', 'Nova K', 'Nova K', 'An independent electronic artist blending synths and soulful vocals.', '$2a$10$HAA.dgefvSiLuH.v2i6tfuwcOttdtrSVUWP.pjI/HagyFVD1VkUSi'),
    ('artist.lofiweekend', 'artist.lofiweekend@wondermusic.local', 'Lofi Weekend', 'Lofi Weekend', 'A producer making laid-back beats for slow mornings and late nights.', '$2a$10$HAA.dgefvSiLuH.v2i6tfuwcOttdtrSVUWP.pjI/HagyFVD1VkUSi'),
    ('artist.moonlit', 'artist.moonlit@wondermusic.local', 'The Moonlit', 'The Moonlit', 'An indie band creating atmospheric guitar-driven songs.', '$2a$10$HAA.dgefvSiLuH.v2i6tfuwcOttdtrSVUWP.pjI/HagyFVD1VkUSi');

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM seed_artists seed
        JOIN users existing ON existing.username = seed.username
        WHERE existing.email <> seed.email
    ) OR EXISTS (
        SELECT 1
        FROM seed_artists seed
        JOIN users existing ON existing.email = seed.email
        WHERE existing.username <> seed.username
    ) THEN
        RAISE EXCEPTION 'A demo artist username or email is already assigned to a different account.';
    END IF;
END
$$;

INSERT INTO genres (name, description, is_featured, sort_order) VALUES
    ('V-Pop', 'Vietnamese pop, from catchy chart favorites to new independent voices.', true, 1),
    ('Pop', 'Melodic pop songs and memorable hooks from around the world.', true, 2),
    ('Rock', 'Guitar-led anthems, alternative sounds, and independent rock.', true, 3),
    ('Hip-Hop & Rap', 'Rhythmic storytelling, rap, and modern hip-hop production.', true, 4),
    ('R&B / Soul', 'Soulful vocals, smooth grooves, and contemporary R&B.', true, 5),
    ('Electronic', 'Electronic music spanning ambient textures to dance rhythms.', true, 6),
    ('Indie', 'Independent music with a distinct point of view.', true, 7),
    ('Jazz', 'Improvisation, expressive instrumentation, and timeless standards.', true, 8),
    ('Lo-fi', 'Relaxed beats and mellow sounds for focus or winding down.', true, 9),
    ('Acoustic', 'Unplugged performances and intimate singer-songwriter tracks.', true, 10)
ON CONFLICT (name) DO NOTHING;

INSERT INTO roles (name, description) VALUES
    ('USER', 'Default registered user role'),
    ('ARTIST', 'Artist account role')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users (username, email, password_hash, display_name, avatar_url, status)
SELECT username, email, password_hash, display_name, NULL, 'ACTIVE'
FROM seed_artists
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT users.id, roles.id
FROM seed_artists seed
JOIN users ON users.username = seed.username
CROSS JOIN roles
WHERE roles.name IN ('USER', 'ARTIST')
ON CONFLICT (user_id, role_id) DO NOTHING;

INSERT INTO artists (user_id, name, bio, avatar_url, is_verified)
SELECT users.id, seed.artist_name, seed.bio, NULL, true
FROM seed_artists seed
JOIN users ON users.username = seed.username
ON CONFLICT (user_id) WHERE user_id IS NOT NULL DO NOTHING;

COMMIT;
