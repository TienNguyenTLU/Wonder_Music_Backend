# Security and performance review

Scope: static review of `Wonder_Music_Backend` and `Wonder_Music_Frontend`. No live deployment, production traffic, external network exposure, database reachability, or proxy configuration was tested.

## Remediated findings

- Playlist mutations and private playlist reads now require owner/admin authorization; playlist-song mutations also check the parent playlist.
- History reads are restricted to the requesting user or an admin; created history uses the authenticated principal.
- Follow creation uses the authenticated principal, user follow listings enforce owner/admin checks, and serialized follows omit the related user object.
- Development credentials, database password, Cloudinary credentials, and JWT signing key are environment-configured rather than embedded in the dev properties.
- Malformed JWTs are rejected safely. Backend lists use `Pageable`/SQL pagination with a default size of 20 and a maximum of 100.

## Remaining security findings

| # | Severity | File | Lines | Vulnerability | Confidence |
|---|----------|------|-------|---------------|------------|
| 1 | 🟠 HIGH | `src/main/resources/application.properties`; `src/main/resources/application-dev.properties` | 2, 15, 21-22; 14, 18-19 | The `dev` profile is enabled by default for local development and enables SQL and DEBUG logs. Keep this configuration out of production. | 10/10 |
| 2 | 🟡 MEDIUM | `src/main/java/com/ms/app/Security/JwtService.java`; `src/main/java/com/ms/app/service/AuthService.java` | 26; 58, 68 | Access tokens remain valid for 240 hours and there is no refresh-token or server-side revocation flow, so a stolen token remains usable until expiry. | 9/10 |

The `dev` profile was re-enabled at the user's request for this development environment. Do not deploy with it active. Reducing token lifetime or adding revocation/refresh changes session behavior and was not done without an explicit decision. Rotate any credentials that may have been exposed before they were moved to environment variables.

## Remaining performance limitations

- List APIs now use database pagination, but the client-side search/sort in `SongList` and `ArtistsPage` applies only to the currently loaded page.
- Some small collection consumers request the first 100 records; their UI does not yet expose further pages.
- No production latency, database query-plan, or bundle-size measurements were available, so performance impact is qualitative.

## Validation

- Frontend: `npm run lint`, `npx tsc --noEmit`, and `npm run build` passed.
- Backend: main-source compile and focused service/JWT unit tests passed.
- Full integration tests require `DATABASE_PASSWORD` for the local PostgreSQL instance; that credential is not available in the current environment.
