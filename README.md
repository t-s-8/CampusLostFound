# Campus Lost & Found

A campus lost-and-found for students and staff: report something lost or found, search what
others have reported, get matched automatically, and claim ownership with proof that an
administrator reviews.

**[Live app](https://campuslostfound-q1m5.onrender.com)** · [The problem](#the-problem) · [How the matching works](#how-the-matching-works) · [Run it locally](#run-it-locally) · [Database design](#database-design)

> First load may take a few seconds: the app runs on a free hosting tier that sleeps when idle.

## The problem

Lost property on a campus is run by a notice board, a group chat and a security desk with a box
behind it. That works for about a day. A post scrolls out of sight, a found item sits in the box with
nothing tying it to the person who lost it, and two students who lost the same kind of thing have no
way to tell whose it is. Nobody records who claimed what, so the item goes to whoever asks first, and
the same conversation happens again next week.

The one tool that existed was a desktop application, so the matching only helped the person sitting
at that machine: nobody standing in the library with a phone could use it.

Three things were missing, then: reports that stay findable, a connection between a lost report and
a found one, and a recorded decision about who owns what.

## The solution

- **Browse without an account.** Anyone can search the campus listings and filter by type and
  location. Signing in is only needed to report or claim.
- **Report an item** as lost or found, with a category, a date and the campus location.
- **Automatic matching.** Every new report is scored against the opposite kind of report and the
  good ones are recorded and surfaced. You do not have to go looking.
- **Claim with proof.** A student who recognises a found item submits the detail that proves it is
  theirs. They cannot claim their own report, and cannot open two claims on one item.
- **Administrator review.** Claims are approved or rejected by an administrator. Approval is a
  single transaction: the claim is approved, the item is marked recovered, related matches are
  confirmed and competing claims on the same item are rejected, or none of it happens.
- **Analytics.** Recovery rate, active reports, pending claims, and the busiest locations and
  categories.

## How the matching works

Every new report is compared against every active report of the opposite type. Five weighted
signals produce a score out of 100, and they add up to exactly 100:

| Signal | Weight | How it scores |
|---|---|---|
| Category | 20 | The same category, whatever the case or spacing. The report form is a dropdown of the campus categories and the API refuses anything else, so two reports cannot disagree about what "Personal Belongings" is called. |
| Campus location | 25 | Same location |
| Date | 15 | Same day 15, within 2 days 12, 5 days 9, 7 days 6, 14 days 3, otherwise 0 |
| Name | 15 | Shared key words in the two names |
| Description | 25 | Shared key words in the two descriptions |

The description carries the most weight after the location, because it is where a student writes the
words that actually identify the item: "brown stitching", "library card", "bus pass". Text is
lowercased, punctuation is stripped, and common words ("the", "with", "found") and words of one or
two letters are dropped. What is left is compared as a set, and the score is twice the shared words
divided by the words on both sides (the Sorensen-Dice coefficient), so a long description is not
punished for being longer than a short one.

Every score can be explained. `MatchBreakdown` keeps the five numbers, and the Possible matches page
shows them next to the score along with the key words the two descriptions share, so
"63.2 = category 20/20 + location 0/25 + date 15/15 + name 15/15 + description 13.2/25" is visible
rather than implied.

A score of **70 or more** is recorded as a possible match. A pair scoring **50 to 69** is shown as a
low confidence suggestion: it is recomputed when the page asks for it, it is never written to the
database, and it cannot be claimed.

Candidates are ranked through a binary max-heap (`MatchPriorityQueue`), ordered by score, then by
recency, then by id, so the strongest candidate comes first. The weights, threshold and text rules
live in `dsa/MatchAlgorithm.java` and `util/Text.java`, and are unit tested directly.

A worked example from the seed data: a lost "Black Leather Wallet" reported at the Student Cafeteria
against the found wallet at the Student Cafeteria, described with the same details, scores
20 + 25 + 15 + 15 + 25 = 100. Move the lost report to the Sports Complex and the same pair scores
20 + 0 + 15 + 15 + 13.2 = 63.2: a low confidence suggestion instead of a match.

## How claim approval stays consistent

Approving a claim touches four tables, and a half-applied approval would leave an item marked
recovered while its claim still reads pending. `ClaimDAO.approveClaimTransaction` runs it as one
pessimistic transaction:

1. `SELECT ... FOR UPDATE` on the claim row, and refuse unless it is `PENDING`.
2. `SELECT ... FOR UPDATE` on the item row, and refuse unless it is a `FOUND` item in a claimable
   state and the claimant is not the person who reported it.
3. Update the claim to `APPROVED` with the reviewer and timestamp.
4. Mark the item `RECOVERED`.
5. Confirm the matches pointing at that item, and mark the claimant's matching lost reports
   recovered.
6. Reject every other pending claim on the same item.
7. Commit. Any failure rolls the whole thing back.

Row locks mean two administrators clicking approve at the same moment cannot both succeed. The
transaction has an integration test that injects a failure mid-way and asserts that nothing was
written.

## Tech stack

| Layer | Choice |
|---|---|
| Language | Java 26 |
| Web | Spring Boot 4.1.2 (Spring MVC), embedded Tomcat |
| Data access | Plain JDBC through hand-written DAOs. No ORM, so the SQL is visible and the transaction above is explicit. |
| Database | MySQL 8, or TiDB Cloud (MySQL-compatible) in production |
| Frontend | Static HTML, CSS and vanilla JavaScript served by Spring Boot. No build step, no framework. |
| Auth | Server-side sessions, PBKDF2-HMAC-SHA256 at 310,000 iterations, CSRF token on every mutating request |
| Tests | JUnit 6, 83 tests in 16 classes run without a database |

## Project structure

```
src/main/java/com/campuslostfound/
  api/        REST controllers, session auth, CSRF and security headers, health check
  service/    Business rules: matching, claims, search, analytics, password hashing
  dao/        JDBC data access, one class per table
  model/      Domain objects: Item, LostItem, FoundItem, Claim, Match, User, Admin
  dsa/        MatchAlgorithm, MatchPriorityQueue, ItemSearch
  database/   Connection configuration and the JDBC connection factory
  ui/         Legacy JavaFX desktop screens (not part of the web app)
src/main/resources/
  static/     The web frontend: index.html, app.js, app.css, bundled fonts
database/     Schema, seed data, and the hosted-database scripts
docs/         ERD, demo guide, deployment notes
```

## Run it locally

You need JDK 26 and a MySQL 8 server.

```bash
# 1. Create the schema and some data
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql

# 2. Point the app at your database
export DB_URL='jdbc:mysql://localhost:3306/campus_lost_found?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USER=root
export DB_PASSWORD=your_password

# 3. Run it
mvn spring-boot:run
```

Open http://localhost:8080. The seed data includes demo accounts; their passwords are documented
in `docs/DEMO_GUIDE.md`. They are development accounts only.

To create your own administrator on a fresh database, set `WEB_BOOTSTRAP_ADMIN_EMAIL` and
`WEB_BOOTSTRAP_ADMIN_PASSWORD` (16 characters or more) before starting. The account is created or
promoted on startup, and the password is hashed with PBKDF2 before it is stored.

## Deployment

The app runs as a Docker container. `Dockerfile` builds the jar with Maven and runs it on a JRE 26
image.

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL, including `sslMode=REQUIRED` for TiDB Cloud and `connectTimeout=10000` |
| `DB_USER` | Database user. On TiDB Cloud Starter this carries the instance prefix, e.g. `3PxY9kPm5BqL7dR.root` |
| `DB_PASSWORD` | Database password. Server-side only, never in the repository. |
| `PORT` | Set by the host |
| `SESSION_COOKIE_SECURE` | `true` behind HTTPS |
| `WEB_BOOTSTRAP_ADMIN_EMAIL` / `WEB_BOOTSTRAP_ADMIN_PASSWORD` | Creates or promotes the first administrator |

Production uses a free TiDB Cloud Starter instance, which is MySQL-compatible. Two differences
from MySQL matter: `CHECK` constraints are parsed but not enforced unless
`tidb_enable_check_constraint` is on, so the score-range check lives in Java rather than in the
schema, and the instance username carries the instance prefix.

`GET /api/health` answers with the process state and the database state. It returns 200 while the
process is running even if the database is down, so an uptime monitor can keep a sleeping free
instance warm without also alarming on a database problem.

## Tests

```bash
mvn test
```

83 tests across 16 classes run anywhere. The four database-backed classes add their own when MySQL
is reachable, and skip themselves when it is not, so a clean checkout passes without a database. Set
`DB_URL`, `DB_USER` and `DB_PASSWORD` to run those too.

What is covered: the matching weights and threshold, the low confidence band, the score breakdown,
text normalisation and key word overlap, the category list and its canonical spellings, the priority
queue ordering, search and filtering, model validation and edge cases, password hashing, claim rules
(self-claim, duplicate claim, wrong item type), and the claim approval transaction including a forced
mid-transaction failure.

CI runs `mvn -B -ntp verify` on JDK 26 for every push and pull request.

## Limitations

Honest list, so nobody is surprised:

- **No email notifications.** Matches appear in the app; nothing is sent.
- **No image upload.** Items are text only.
- **One instance.** Sessions live in memory, so the app does not scale horizontally as written.
- **No rate limiting** on login or registration.
- **Free-tier hosting.** The web service sleeps when idle and takes about a minute to wake.
- **No campus single sign-on.** Any email address can register.
- **The JavaFX desktop app is legacy.** The `ui/` package and its Maven dependencies are still in
  the project; the web app does not use them.

## Database design

Five tables in third normal form: `users`, `locations`, `items`, `matches`, `claims`. `items` holds
both lost and found reports with a type discriminator; `matches` is a join table between one lost
and one found item with a score and a status; `claims` references the item, the claimant and the
reviewing administrator.

Foreign keys are enforced, with `ON DELETE CASCADE` for matches and claims hanging off an item and
`ON DELETE RESTRICT` where deleting would orphan history. Indexes cover the foreign keys, the
`(item_type, status)` pair the browse query filters on, category, date and score. The ERD is in
`docs/ERD.mmd`.

## Coursework notes

This started as a college project for an OOP and RDBMS evaluation, so the code is deliberately
explicit about the concepts it demonstrates: an abstract `Item` with `LostItem` and `FoundItem`
subclasses and polymorphic `isClaimable()`; a custom exception hierarchy
(`CampusLostFoundException` and its three subtypes); constructors with overloading; encapsulation
with validation in setters; and a normalized schema with constraints, indexes and an ACID
transaction. `docs/DEMO_GUIDE.md` walks through those for a viva.
