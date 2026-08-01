# Ravelry API — integration reference

Source: https://www.ravelry.com/api (full docs, last-updated stamp on that page: 2026-06-18).
Compiled: 2026-07-31. Re-verify against the live docs before trusting on a future date — no
version-pinning exists for this API, it's a single evolving doc page.

## Cost

- Free. No paid tier found anywhere in the docs for any auth method (read-only, personal-key,
  OAuth2, OAuth1.0a). Only money references in the whole doc are unrelated commerce features:
  In Store Sales wholesale billing, pattern-seller invoicing.
- Signup: free "Ravelry Pro" account at `ravelry.com/pro/developer`. "Pro" is Ravelry's umbrella
  label for anyone doing developer/business/seller/advertiser activity on the platform — does
  **not** imply you need to be a registered business. Business-name/address/invoice fields on
  signup are unconfirmed specifics (that form sits behind login, couldn't fetch it) — best guess:
  put personal name for "business name", leave invoice email blank (form itself says it's only
  for pattern-sales/advertising billing), "purpose" dropdown options unconfirmed.

## Auth methods (3 total)

| Method | Grants | Setup | Notes |
|---|---|---|---|
| **Basic Auth, read-only** | Any method NOT marked `authenticated` in docs (patterns/yarns/shops search+show, etc — public data only) | App-level username/password from Apps tab | Simplest. Cannot touch any specific user's private data (their projects, library, stash) |
| **Basic Auth, personal account access** | **Full access** to the one Ravelry account it's tied to | access key (username) + **personal key** (not secret key) as password | "Intended for personal projects" per docs, verbatim. No scope negotiation — personal key = everything, including what OAuth scopes gate (e.g. `library-pdf`) |
| **OAuth 2.0** | Per-user, scoped, works for accounts you don't own | client_id/secret + registered redirect URI(s) | Required only if the app needs to support *other* users' Ravelry accounts, not just the developer's own |

OAuth 1.0a also exists (`oauth/request_token`, `oauth/access_token`, `oauth/authorize`) — long-lived
tokens, expire on inactivity/revocation. Not otherwise investigated; OAuth 2.0 is the modern path.

All methods require SSL (HTTPS) — plain HTTP basic auth over http:// returns 403.

## OAuth 2.0 mechanics

- URLs: `https://www.ravelry.com/oauth2/auth` (authorize), `https://www.ravelry.com/oauth2/token`
- Token exchange: client_id/secret go in the `Authorization` header (HTTP Basic). Form-param
  ("body auth") submission is **explicitly unsupported**.
- Token lifetime: **24 hours**. Request `offline` scope to get a refresh token; without it you
  must re-run the full authorize flow on expiry. Handle `401` by re-authenticating.
- Scopes (space-delimited, multiple allowed): `offline` (refresh token), `forum-write`,
  `message-write`, `patternstore-read`, `patternstore-pdf` (limited access, by request),
  `deliveries-read`, `library-pdf` (see caveat below), `profile-only` (minimal: only
  `/current_user.json`), `carts-only` (minimal: only `/carts/*.json`).
- **No `projects`/`stash`/`library`-read scope exists.** Plain OAuth authorization (no extra scope)
  already grants read access to the user's own projects/stash/queue/favorites — the listed scopes
  are only for *additional* privileges beyond default read access.
- `library-pdf` caveat (from `product_attachments/generate_download_link` docs): tokens requesting
  this scope **expire faster than normal** and requesting it shortens the whole token's lifetime,
  not just PDF-related calls. Ravelry's own recommendation: **hold two separate tokens per user** —
  a normal one, and a separate `library-pdf`-scoped one — so routine calls aren't penalized.
- PKCE: **not mentioned anywhere in the docs.** Not confirmed present or absent — searches turned up
  nothing Ravelry-specific. Matters because a mobile app with no backend is an OAuth "public
  client" with nowhere safe to store `client_secret`.
- Real precedent found: a working iOS implementation (OAuthSwift library, Medium article "Authenticating
  Ravelry API Using OAuthSwift") registers a custom-scheme redirect URI
  (`appname://oauth-callback/ravelry`) with Ravelry successfully — confirms custom-scheme redirects
  work for native apps. That implementation stores `client_secret` directly in app code, no PKCE,
  no stated security concern — i.e. prior art accepts the extractable-secret risk rather than
  solving it. Two honest options for this project: accept the same risk, or proxy the token
  exchange through a backend (infrastructure this project doesn't have).

## Rate limits / status codes

- `429 Too Many Requests`: generic rate limit signal, method-specific limits noted in each method's
  docs where they exist.
- `generate_download_link` (PDF download): explicit **100 requests/day per user** limit — design
  around it (cache downloaded PDF URLs/files locally, don't regenerate on every app open).
- `504 Gateway Timeout`: any single request over 10s is cancelled. If paginating, keep `page_size`
  reasonable — a `page_size <= 100` timeout is considered Ravelry's bug, not yours.
- `413 Request Entity Too Large`: per-method POST size limits apply; image uploads capped at 50MB
  total per multipart POST.

## Endpoints relevant to this app

### Pattern lookup (read-only key sufficient, no user auth needed)
| Call | Returns |
|---|---|
| `GET /patterns/search.json?query=cowl` | Text search across pattern database |
| `GET /patterns/{id}.json` | Full detail: designer, gauge, needle sizes, yardage, photos, notes |
| `GET /patterns.json?ids=600+601` | Batch lookup, multiple IDs in one call |

### Linking a user's own project/pattern (needs personal-key or OAuth — marked `authenticated`)
| Call | Returns |
|---|---|
| `GET /projects/{username}/list.json` | User's Ravelry projects — each already has `pattern_id` + `pattern_name`, no extra lookup needed |
| `GET /projects/{username}/{id}.json` | Full project detail |
| `GET /people/{username}/library/search.json` | User's pattern library (owned/downloaded patterns) — each result is a `Volume` with `pattern_id`/`pattern_source_id` |

### Downloading a library PDF (needs `library-pdf` permission — free via personal key, needs explicit OAuth scope otherwise)
1. `GET /volumes/{id}.json` or library search above → find the `Volume`, read `volume_attachments`
   array, each has a `product_attachment_id`
2. `POST /product_attachments/{id}/generate_download_link.json` → returns `DownloadLink { url,
   activated_at, expires_at }` — an expiring, direct-download URL for the PDF file itself
3. Capped at **100 requests/day per user** (see Rate limits above) — cache the downloaded file,
   don't regenerate the link on every open.

### `download_location` — a second, undocumented-until-found download path (discovered 2026-08-01)

`GET /patterns/{id}.json` also returns a `download_location: { type, free, url }` field not
mentioned anywhere in the public docs. When `type == "ravelry"`, `url` is a direct authenticated
download of the pattern PDF with **no rate limit** — a real alternative to
`generate_download_link`'s capped path, but only for patterns Ravelry itself hosts the file for
(this app's `RavelryLinkViewModel.downloadPatternPdf()` uses this path). When `type == "external"`,
the pattern's actual file lives off-Ravelry (a blog/shop) and can't be fetched via the API at all —
correct behavior on hitting this is to surface an error, not fail silently.

**These two paths are not interchangeable.** A pattern being in a user's *library* (has a
`volume_attachments` entry, i.e. `has_downloads: true` from library search) and a pattern's own
`download_location.type` being `"ravelry"` are independent facts — verified directly on a real
account 2026-08-01: the account's one linked *project* used a pattern with
`download_location.type == "external"` (not downloadable via either path from within Ravelry), while
a *different*, library-attached pattern in the same account (`Sunflower Cup Coasters`, added via the
"save PDF to library" step on ravelry.com) had `download_location.type == "ravelry"` and downloaded
successfully. This app's current download flow only checks `download_location` — it does not fall
back to the library's `generate_download_link` path for patterns that are library-attached but
`download_location.type != "ravelry"`. Most real-world (non-free, purchased/library-saved) patterns
likely need that fallback in practice; it's tracked as an open gap, not yet built.

**`download_location.url` comes back as plain `http://`, not `https://`.** Android's default network
security config blocks cleartext by default (targetSdk 28+), so using the URL as-is fails with
`CLEARTEXT communication ... not permitted`. Confirmed via `curl -I` that the same path serves
`https://` fine and 302s to a signed, expiring download URL — the fix is a scheme rewrite
(`url.replaceFirst("http://", "https://")`) before the request, not a network-config exception.

## Design implication for this app (single-user, no backend)

Personal-key Basic Auth covers every use case investigated so far — pattern lookup, project/pattern
linking, PDF download — with **no OAuth flow, no client_secret storage problem, no redirect URI,
no dual-token juggling**. The only cost is that the key isn't scoped: it's full access to the
user's account by design ("intended for personal projects", per Ravelry's own docs). Given this app
is currently single-user with no server component, personal-key is the pragmatic choice; OAuth2
only becomes necessary if the app ever needs to support *other* Ravelry users' accounts, at which
point the PKCE gap above needs a real answer (proxy backend, most likely).

## Implementation status (2026-07-31)

**Proof-of-life verified on-device.** `RavelryClient` (Ktor 3.5.1 + kotlinx-serialization 1.11.0,
`composeApp/src/commonMain/kotlin/com/aparna/knitrowcounter/ravelry/RavelryClient.kt`) calls `GET
/current_user.json` with personal-key Basic Auth. Tested against a real, freshly-created Ravelry
account (empty — no projects/library/stash yet, irrelevant for this call) on an Android emulator;
returned the correct username via logcat + Toast. Confirms the whole chain — credential →
Ktor/OkHttp → HTTPS → Basic Auth → kotlinx.serialization JSON parse — actually works, not just
compiles.

**Not yet built**: the project/pattern-linking picker, the `Pattern` table, PDF download flow, or
the real credential-entry UX. Current credentials are dev-only (`local.properties` → `BuildConfig`
→ read once in `MainActivity`, see `androidApp/build.gradle.kts` and `MainActivity.kt`) —
explicitly throwaway, not something to build the real feature on top of as-is. Next real step is
an in-app settings screen backed by DataStore Preferences so the key lives in app storage, not a
build file.

## Open / unconfirmed

- Ravelry Pro account signup form fields (business name/address/invoice/purpose dropdown) — never
  actually seen, page requires login.
- Whether Ravelry's OAuth2 server accepts PKCE `code_challenge` params at all.
- Exact behavior/options of the account-purpose dropdown on signup.
