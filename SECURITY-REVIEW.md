# Security and performance review

Review date: 2026-12-14

Scope: static review of `Wonder_Music_Backend` and `Wonder_Music_Frontend`. No live deployment, production traffic, external network exposure, database reachability, or proxy configuration was tested.

## Security findings

| # | Severity | File | Lines | Vulnerability | Confidence |
|---|----------|------|-------|---------------|------------|
| 1 | 🟠 HIGH | `src/main/java/com/ms/app/service/PlaylistServiceImpl.java`; `src/main/java/com/ms/app/service/PlaylistSongServiceImpl.java` | 56, 82-117; 26, 42-50 | Playlist reads and mutations do not consistently enforce ownership or privacy; authenticated users may access or change other users' private playlists. | 10/10 |
| 2 | 🟡 MEDIUM | `src/main/java/com/ms/app/controller/HistoryController.java` | 24 | A caller can request another user's listening history by supplying that user's ID. | 10/10 |
| 3 | 🟡 MEDIUM | `src/main/java/com/ms/app/service/FollowServiceImpl.java` | 23-27 | A caller can create follow records for another account by supplying its user ID. | 9/10 |
| 4 | 🟠 HIGH | `src/main/resources/application.properties` | 2, 15, 19-20 | The default configuration activates the dev profile, which can seed demo accounts; SQL output and DEBUG logging are enabled unless overridden at deployment. | 10/10 |

### Recommended remediation

1. Enforce playlist owner/admin checks on every mutation and private read. Restrict public listing to public playlists; authorize playlist-song operations against the parent playlist.
2. Derive the history user ID from the authenticated principal, or require an explicit owner/admin authorization check.
3. Derive the follower from the authenticated principal; reject or ignore a client-supplied follower ID.
4. Require the dev profile to be explicitly selected for local development. Disable SQL and DEBUG logging in the deployable default configuration.

These are findings only; no authorization behavior or profile defaults were changed as part of this report.

## Performance and cleanup findings

- Song and playlist list operations return unbounded `List` results. For example, the song list routes in `SongController` use repository methods returning all matches, and playlist listing uses `PlaylistServiceImpl.findAll()`. As data grows, these routes can increase database work, response size, memory use, and frontend rendering time. Add API pagination and update callers to consume it; do not silently cap results because that would hide older records.
- No clear unused frontend code was reported by ESLint. Existing tests were retained rather than removed, since they protect application behavior.
- No production latency, database query-plan, or bundle-size measurements were available, so performance impact is qualitative.

## Validation

- Frontend: `npm run lint`, `npx tsc --noEmit`, and `npm run build` passed.
- Backend: `.\mvnw.cmd test` passed (19 tests, 0 failures, 0 errors).
