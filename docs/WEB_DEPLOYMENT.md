# Campus Lost & Found Web App

The JavaFX desktop app remains available. The same Maven project now also runs a Spring Boot web app with a browser UI at `/` and JSON endpoints under `/api`. Both versions reuse the current Java services, JDBC DAOs, MySQL schema, weighted matching algorithm, and transactional claim approval.

## Run locally

1. Start MySQL and create the existing `campus_lost_found` schema using `database/schema.sql` only for a new/local database. That script drops and recreates tables.
2. Set `DB_URL`, `DB_USER`, and `DB_PASSWORD` in the server environment (or use the ignored `src/main/resources/db.properties`). Never put these values in browser code or commit them.
3. Start the web app with `mvn spring-boot:run`; open `http://localhost:8080`. The JavaFX desktop app can still run with `mvn javafx:run`.
4. Create the first administrator using `WEB_BOOTSTRAP_ADMIN_EMAIL`, `WEB_BOOTSTRAP_ADMIN_PASSWORD` (at least 16 characters), and optionally `WEB_BOOTSTRAP_ADMIN_NAME`. These variables are read only by the server. The configured account is made an administrator and its password is securely hashed at startup. Keep those variables private.

## Free deployment: TiDB Cloud Starter and Render

The free Aiven MySQL tier was retired on 21 December 2026, so this project now uses a free
**TiDB Cloud Starter** instance, which speaks the MySQL protocol. Nothing in the Java code changes:
it is the same JDBC driver and the same SQL, with two differences noted below.

1. **Create the database.** Sign in at tidbcloud.com, create a **Starter** instance in the region
   nearest your Render service, and open **Connect** when it is available. Note three things on
   that screen:
   - the **username carries the instance prefix**, for example `ab12cd34ef56.root`, not `root`
   - the port is **4000**, not 3306
   - the default database is called **`test`**

2. **Allow your host through the firewall.** In the instance's network settings, add `0.0.0.0/0`.
   Render's free tier has no fixed outbound IPs, so a rule limited to your own IP will block the
   deployed app and look like a wrong password.

3. **Create the schema and data.** In the TiDB SQL editor, connected to `test`, run these three
   files in order. They never drop or truncate anything:
   - `database/schema-tidb.sql`
   - `database/seed-tidb-locations.sql`
   - `database/seed-tidb-demo.sql`

   Do not run `database/schema.sql` or `database/seed.sql` here: those are for a local MySQL and
   they drop and truncate tables.

4. **Deploy to Render.** Create a **Web Service** from the repository with the Docker runtime.
   Render detects the included `Dockerfile`; the app binds to its `PORT` environment variable.

5. **Set the environment variables** listed below. `DB_URL` must include `sslMode=REQUIRED`, since
   TiDB Cloud refuses plaintext connections.

6. **Deploy, then check `GET /api/health`.** It returns 200 with `"database":"up"` when everything
   is wired correctly, and 200 with `"database":"down"` when the app is up but cannot reach the
   database, which points at the URL, the credentials or the firewall rule.

### What is different on TiDB

- **`CHECK` constraints are parsed but not enforced** unless `tidb_enable_check_constraint` is on.
  The score range that `database/schema.sql` enforces in the schema is therefore enforced in
  `MatchAlgorithm` on TiDB, and `schema-tidb.sql` leaves the constraint out rather than pretending.
- **Connections are closed more aggressively.** TiDB terminates connections idle for around five
  minutes and recommends a maximum connection lifetime of about five minutes in a pool. The app
  opens a connection per request, so this does not affect it today; it will matter the day anyone
  adds a connection pool.

### Keeping a free instance awake

Render spins a free web service down after 15 minutes without traffic and takes about a minute to
wake it. A free uptime monitor pointed at `/api/health` every 5 minutes keeps it awake and emails
you when it stops answering. Because `/api/health` always returns 200 while the process is alive,
add a second check that looks for `"database":"up"` in the body if you also want to be told when
the database is the thing that broke.

## Environment variables

| Variable | Required | Purpose |
|---|---|---|
| `PORT` | Set by Render | HTTP listener port |
| `DB_URL` | Yes | JDBC URL to the hosted MySQL-compatible database, including `sslMode=REQUIRED` and `connectTimeout=10000` |
| `DB_USER` | Yes | Database username, server only. On TiDB Cloud Starter this carries the instance prefix. |
| `DB_PASSWORD` | Yes | Database password, server only |
| `SESSION_COOKIE_SECURE` | Production | Set `true` behind HTTPS; leave `false` for local HTTP |
| `WEB_BOOTSTRAP_ADMIN_EMAIL` | For a new database | Creates/promotes the first admin account |
| `WEB_BOOTSTRAP_ADMIN_PASSWORD` | For a new database | Private bootstrap password (16+ chars) |
| `WEB_BOOTSTRAP_ADMIN_NAME` | Optional | Admin display name |

## API outline

- `GET /api/health` (liveness, no auth, returns 200 while the process is running)
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`
- `GET /api/locations`, `GET/POST /api/items`
- `GET /api/matches`
- `GET /api/claims/mine`, `POST /api/claims`, and `POST /api/claims/{id}/approve|reject`
- Admin only: `GET /api/admin/analytics`, `GET /api/claims/admin/pending`, `GET /api/claims/admin/all`

Mutating API requests require the session CSRF token returned by `GET /api/auth/csrf`; the bundled browser app handles it. Session authentication and admin checks run on the server. Public item browsing returns active reports and reports that already have a possible match. Registration always creates a student account; only the server-configured bootstrap account can be promoted to administrator.
