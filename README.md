# TaxScanner API (Spring Boot)

Implements every endpoint the React frontend expects — see the API
contract doc (`taxscanner-api-contract.md`) for the full request/response
spec this was built against. This is not a parallel system: **it reads
and writes the exact same `ts_*` tables** the existing CodeIgniter
WhatsApp bot uses, so a receipt filed over WhatsApp shows up on the web
dashboard immediately, and vice versa.

## Quick start

```bash
cp .env.example .env
# edit .env if needed, then either:

docker compose up -d          # starts MySQL only
mvn spring-boot:run           # run against it

# or point DB_URL/DB_USERNAME/DB_PASSWORD in .env at your existing
# MySQL instance where the PHP app already lives — see "Pointing at an
# existing database" below.
```

Spring Boot doesn't auto-load `.env` files. Either export the vars
yourself before running:

```bash
set -a; source .env; set +a
mvn spring-boot:run
```

...or pass them as `-D` system properties / real environment variables
in however you deploy this (Docker, systemd, your CI/CD). Every value in
`application.yml` reads from an env var with a sensible local-dev
default, so nothing here is hardcoded to my machine.

The API comes up on `http://localhost:8080`. The React app's
`vite.config.js` already proxies `/api` there in dev.

## Project layout

```
src/main/java/com/taxscanner/api/
  entity/       JPA entities — one per ts_* table, field-for-field match
                to Taxscanner_m::install()
  repository/   Spring Data repositories
  service/      Business logic — one service per API resource, plus
                KraVerificationService, WhatsAppNotificationService,
                OtpService, StorageService, Csv/PdfExportService
  controller/   REST controllers — thin, delegate straight to services
  dto/          Request/response shapes — see the @JsonProperty notes
                below, the JSON contract is genuinely mixed-case
  security/     JWT issuing/validation, SecurityContext population
  config/       Spring Security + CORS wiring
  exception/    ApiException hierarchy -> {error, message} JSON
  util/         PhoneUtils (masking), DateUtils (two date formats!),
                RoleMapper (owner/delegate <-> owner/manager)
src/main/resources/
  application.yml, application-dev.yml
  db/migration/V1__init_schema.sql     mirrors the PHP schema exactly
  db/migration/V2__web_app_additions.sql   additive-only (is_admin, ts_otp_codes)
```

## Design decisions worth knowing about

**One database, two backends.** `V1__init_schema.sql` is a byte-for-byte
mirror of `Taxscanner_m::install()` — same table names, same column
names, same types. The JPA entities map onto those tables directly. This
means:
- Deploying this API does **not** migrate or duplicate any data.
- The PHP bot keeps working completely unmodified.
- `V2` adds exactly two things the bot has no concept of: `ts_users.is_admin`
  (a flag for the web dashboard's Admin tab) and a new `ts_otp_codes` table
  (the bot never needed OTP — it trusts a WhatsApp number the instant it
  texts in; a browser session needs an explicit "prove you control this
  number" step). Neither addition touches a column or table the bot reads.

**Pointing at an existing database.** If you're running this against a
database where the PHP app has *already* created `ts_users`, `ts_accounts`,
etc., don't let Flyway try to run `V1` again — it'll fail on "table already
exists." Instead, baseline it once:
```bash
mvn flyway:baseline -Dflyway.baselineVersion=1 -Dflyway.url=... -Dflyway.user=... -Dflyway.password=...
```
Flyway will then apply `V2` (the new, additive stuff) normally on next
startup, and leave `V1`'s tables alone since it now considers that version
already applied.

**owner/delegate vs. owner/manager.** The database and the PHP bot's code
use "delegate." The React frontend and the API contract call the exact
same thing "manager." `RoleMapper` is the one and only place that
translates between them — if you're adding a new endpoint that touches
roles, use it rather than hardcoding either string.

**The JSON contract is deliberately mixed-case, not sloppy.** `ReceiptDto`
and the `AccountDto` embedded in login responses use snake_case
(`kra_pin`, `supplier_name`, `invoice_amount`...) via explicit
`@JsonProperty` annotations, because the frontend reads them off plain JS
objects (`r.supplier_name`). `AdminStatsResponse` uses plain camelCase
(`pinsRegistered`, `activeOwners`...) with **no** `@JsonProperty`,
because that's what `Admin.jsx` reads. Don't "fix" this into one
consistent style without also updating the frontend — I verified this
mismatch against the actual frontend code rather than guessing, see the
API contract doc's section 1 for the full reasoning.

**`AdminStatsResponse.recentPins` is `List<String[]>`.** Ugly, but it's
what `Admin.jsx` currently expects — an array of 4-element arrays, not
objects. Flagged in the contract doc as worth cleaning up; kept as-is
here so this works against the frontend as it exists today. If you
change it to a proper `RecentPinDto {kraPin, type, ownerPhone,
registeredOn}`, update `Admin.jsx`'s `r[0]`/`r[1]`/etc. indexing at the
same time.

**KRA verification and Twilio are both pluggable.** `KraVerificationService`
is an interface; `MockKraVerificationService` is a deterministic stand-in
so the API runs without real KRA credentials. Implement the same
interface against the real KRA endpoint (the one `Curl::taxscannerRequests`
already calls in the PHP app) when you have credentials, give it a
different `@Profile`, and remove or profile-gate the mock. `Twilio*` is
real (it actually calls Twilio's API) but logs instead of sending
whenever `TWILIO_ENABLED=false`, so local dev doesn't need live
credentials either — watch the console for `[WHATSAPP-MOCK]` lines to
get OTP codes while testing.

**File storage.** `StorageService` resolves paths exactly the way the PHP
app does — every path stored on a receipt already includes an
`uploads/` prefix (that's what `download_media_locally()` stores), so
`app.storage.base-path` should point at the PHP app's *webroot*
(FCPATH), not at the `uploads/` folder itself. There's deliberately no
public static-file route for these — every download goes through
`ReceiptController`'s authenticated, access-checked endpoints instead,
so a receipt image can never be fetched by guessing a URL.

**Auth is JWT bearer, not sessions.** There's no username/password
anywhere — identity is phone number + WhatsApp OTP, matching the
product's phone-first design end to end. `POST /api/auth/otp/send`
requires the phone to already be a registered `ts_users` row (i.e.
they've registered via the WhatsApp bot first); this endpoint
deliberately does not create new identities, unlike the bot's own "Hi"
flow.

## Things I did not build (by design, given the scope of this ask)

- **No real KRA integration.** `MockKraVerificationService` returns
  deterministic fake data. Swap in a real implementation before
  production — see above.
- **No token blacklist / real server-side logout.** JWTs are valid until
  they expire (7 days by default). `POST /api/auth/logout` is a 204
  no-op; the frontend clears its own stored token. Add a blacklist table
  if you need to force-revoke a session before expiry.
- **No rate limiting on OTP send/verify.** Add one before this is
  internet-facing — brute-forcing a 6-digit code without rate limiting
  is exactly the kind of thing that will get abused.
- **No automated tests.** Given everything else in scope, I didn't get
  to writing a test suite. `spring-boot-starter-test` + `spring-security-test`
  + H2 are already in `pom.xml` if you want to add one — nothing about
  the design should make that hard, services are constructor-injected
  and don't reach for static state anywhere except `UserPrincipal.current()`.
- **I could not compile this.** My sandbox can't reach Maven Central, so
  I never ran `mvn compile` against real dependency jars. I did do a
  thorough manual pass — package/directory consistency, brace/paren
  balance, every DTO constructor call cross-checked against its field
  order, every repository method call cross-checked against its
  declaration, every record accessor cross-checked against its record's
  field names — but that's not a substitute for an actual compiler. Run
  `mvn compile` yourself as the first step before anything else.
