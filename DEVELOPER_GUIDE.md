# RAS — RADIUS Administration System: Developer Guide

RAS is the management plane for a **FreeRADIUS 3.2** + **MySQL 8** AAA deployment. Administrators manage NAS
clients, users, groups and attributes through a Thymeleaf web UI (`/admin`) or a versioned REST API
(`/api/v1`). FreeRADIUS reads the same MySQL tables directly through `rlm_sql`.

| Component | Version (verified) |
|---|---|
| Spring Boot | 4.2.0 (Spring Framework 7, Spring Security 7, Hibernate 7) |
| Java | 21 |
| MySQL | 8.4 LTS (`mysql:8.4` image) |
| FreeRADIUS | 3.2.11 (`freeradius/freeradius-server:latest-3.2` image) |
| springdoc-openapi | 3.2.1 |
| UI | Thymeleaf 3.1, Bootstrap 5.3.8, Material Design 3 styling (Roboto + Material Symbols) |

**Contents**

1. [System architecture](#1-system-architecture)
2. [Database schema & RADIUS operators reference](#2-database-schema--radius-operators-reference)
3. [Password hashing strategy](#3-password-hashing-strategy)
4. [Local setup & Docker deployment](#4-local-setup--docker-deployment)
5. [REST API reference](#5-rest-api-reference)
6. [Scaling & high availability](#6-scaling--high-availability)
7. [Project layout](#7-project-layout)
8. [Behaviors verified against FreeRADIUS 3.2.11](#8-behaviors-verified-against-freeradius-3211)

---

## 1. System architecture

```mermaid
flowchart LR
    subgraph Access["Access layer"]
        U1["End users<br/>(Wi-Fi, VPN, PPPoE, 802.1X)"]
        NAS["NAS devices<br/>switches, WLCs, BRAS, VPN"]
    end

    subgraph AAA["AAA layer (UDP 1812/1813)"]
        FR1["FreeRADIUS 3.2<br/>rlm_sql + rlm_sql_mysql"]
        FR2["FreeRADIUS 3.2<br/>(N nodes)"]
    end

    subgraph Data["Data layer"]
        DB[("MySQL 8<br/>nas, radcheck, radreply,<br/>radgroup*, radusergroup,<br/>radacct, radpostauth,<br/>admin_user, SPRING_SESSION")]
        RO[("MySQL read replica(s)")]
    end

    subgraph Mgmt["Management plane (HTTP 8080)"]
        LB["Load balancer"]
        APP1["Spring Boot 4<br/>REST /api/v1 + UI /admin"]
        APP2["Spring Boot 4<br/>(N stateless nodes)"]
    end

    ADM["Admins / NOC<br/>browser, scripts, CI"]

    U1 --> NAS
    NAS -- "Access-Request<br/>Accounting-Request" --> FR1
    NAS -.-> FR2
    FR1 -- "authorize: SELECT radcheck / radreply / groups<br/>accounting: INSERT/UPDATE radacct<br/>post-auth: INSERT radpostauth<br/>startup: SELECT nas" --> DB
    FR2 -.-> DB
    DB -- "GTID replication" --> RO
    ADM --> LB --> APP1 & APP2
    APP1 -- "JPA / HikariCP<br/>Flyway migrations" --> DB
    APP2 -.-> DB
```

The same picture in ASCII:

```
 End user ──► NAS ──UDP 1812/1813──► FreeRADIUS 3.2 (1..N) ──rlm_sql_mysql──► MySQL 8 ◄──JPA/HikariCP── Spring Boot 4 (1..N) ◄── LB ◄── Admin
                                       (no admin logic here)      least-privilege   (single source            stateless; sessions
                                                                   account          of truth)                 in MySQL
```

### Design principles

* **The app is never in the packet path.** FreeRADIUS talks to MySQL directly. Restarting or scaling the app never
  affects authentication, and an app outage only blocks *changes*.
* **MySQL is the contract.** Table and column names are exactly the stock FreeRADIUS schema, so the stock
  `queries.conf` works unchanged and any FreeRADIUS-aware tool can share the database.
* **Least privilege.** FreeRADIUS logs in as `freeradius`. That account can only `SELECT` users/groups/NAS rows,
  `INSERT/UPDATE` `radacct` and `INSERT` `radpostauth`. Only the app account (`ras`) can change users, groups or NAS
  clients. (Verified: an `INSERT` into `radcheck` as `freeradius` fails with `ERROR 1142`.)
* **Stateless app nodes.** The REST API uses HTTP Basic with `SessionCreationPolicy.STATELESS`. The web UI keeps its
  session in MySQL through Spring Session JDBC, so a load balancer needs no sticky sessions.

### Request flows

**Access-Request (PAP):**
`sites-enabled/default` → `authorize { filter_username, preprocess, chap, mschap, eap, sql, pap }`.
`sql` loads the user's `radcheck` rows (the hashed password goes into the *control* list), then `radreply`, then the
user's groups in priority order. `pap` sets `Auth-Type = PAP`, and `authenticate { pap }` hashes the submitted
password with the stored salt and compares. `post-auth` strips `User-Password`/`CHAP-Password` from the request,
then `sql` writes one `radpostauth` row.

**Accounting-Request:**
`preacct { preprocess, acct_unique }` builds `Acct-Unique-Session-Id`, and `accounting { sql }` runs the stock
start / interim-update / stop queries against `radacct`, keyed on `acctuniqueid`.

**Admin change:** browser/API → Spring Security (BCrypt) → service layer (validation, hashing, cache eviction) →
JPA → MySQL. FreeRADIUS sees user, group and attribute changes on the **next request** (no caching in `rlm_sql`).
**NAS changes need a FreeRADIUS restart**, because `read_clients` loads the `nas` table once at startup.

---

## 2. Database schema & RADIUS operators reference

The schema lives in `src/main/resources/db/migration/`:

| Migration | Contents |
|---|---|
| `V1__freeradius_schema.sql` | Stock FreeRADIUS 3.2 MySQL schema (all 8 tables) with InnoDB/utf8mb4, plus additive indexes |
| `V2__admin_users.sql` | `admin_user` (portal accounts, BCrypt) |
| `V3__spring_session.sql` | `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES` |

`V1` is the **single source of truth** for the RADIUS DDL. Flyway applies it on an empty database. In Docker,
MySQL's entrypoint runs the same file from `/docker-entrypoint-initdb.d` on first boot, and Flyway then
*baselines* at version 1 (`spring.flyway.baseline-on-migrate=true`) and applies only V2+. You can also apply it by
hand: `mysql radius < src/main/resources/db/migration/V1__freeradius_schema.sql`.

### Tables

| Table | Written by | Read by | Purpose |
|---|---|---|---|
| `nas` | RAS | FreeRADIUS (startup) | RADIUS clients: `nasname` (IP or CIDR), `secret`, `type`, `server` |
| `radcheck` | RAS | FreeRADIUS (every auth) | Per-user check items, including hashed passwords |
| `radreply` | RAS | FreeRADIUS (every auth) | Per-user reply items returned in Access-Accept |
| `radgroupcheck` | RAS | FreeRADIUS | Group check items (e.g. `Simultaneous-Use`) |
| `radgroupreply` | RAS | FreeRADIUS | Group reply items (VLAN, timeouts, rate limits) |
| `radusergroup` | RAS | FreeRADIUS | User → group membership with `priority` |
| `radacct` | FreeRADIUS | RAS (read-only) | Accounting sessions; `acctstoptime IS NULL` = online |
| `radpostauth` | FreeRADIUS | RAS (read-only) | Accept/Reject log |

FreeRADIUS has **no users table and no groups table**. A *user* exists while it has at least one `radcheck` row. A
*group* exists while any of `radgroupcheck`, `radgroupreply` or `radusergroup` mentions it. RAS treats both as
aggregates: `RadiusUserService` and `GroupService` manage all of their rows together.

### Indexes for throughput

The stock indexes cover FreeRADIUS's own queries: `radcheck.username(32)`, `radreply.username(32)`,
`radusergroup.username(32)`, `radacct.acctuniqueid` (UNIQUE: every interim update and stop is an `UPDATE ... WHERE
acctuniqueid = ?`), `radacct.acctstoptime`, `radacct.nasipaddress` and others. RAS adds:

| Index | Serves |
|---|---|
| `radacct (acctstoptime, nasipaddress)` | "Who is online" per NAS; Accounting-On/Off bulk close |
| `radacct (username, acctstarttime)` | Per-user session history |
| `radusergroup (groupname(32))` | Group member listing |
| `radpostauth (authdate)` | Time-ordered log browsing; retention purges |
| `nas (nasname)` UNIQUE | FreeRADIUS refuses duplicate client addresses, so SQL refuses them too |

### RADIUS operators

The `op` column (`CHAR(2)`) means different things depending on the table.

**In check tables (`radcheck`, `radgroupcheck`), the operator decides between two behaviors:**

* `:=`, `=` and `+=` are **assignments**. The row is copied into the request's *control* list, as configuration for
  this request.
* Every other operator is a **comparison** against the *incoming request*. The user or group only matches if the
  comparison is true. A failed user-level comparison rejects the request; a failed group-level comparison skips
  that group.

**In reply tables (`radreply`, `radgroupreply`)**, every row is merged into the Access-Accept.

| Op | Name | Check table behavior | Reply table behavior | Typical use |
|---|---|---|---|---|
| `:=` | Set | Set in control list, **replacing** any existing value | Set, replacing any existing value | **All password attributes** (`Crypt-Password := $6$...`), `Simultaneous-Use := 1`, a user's `Session-Timeout := 7200` overriding the group |
| `=` | Add if absent | Add to control only if not already present | Add only if not already present | Group defaults that users can override: `Session-Timeout = 3600` |
| `+=` | Append | Append another instance | Append another instance | Multi-valued attributes: `Cisco-AVPair += "ip:inacl#1=..."` |
| `==` | Equal | Request attribute must equal value | – | `NAS-IP-Address == 10.0.0.1`, `Calling-Station-Id == aa-bb-cc-dd-ee-ff` (MAC binding) |
| `!=` | Not equal | Must not equal | – | `NAS-Port-Type != Virtual` |
| `>` `>=` `<` `<=` | Numeric compare | Numeric comparison | – | `NAS-Port <= 48` |
| `=~` `!~` | Regex | Must (not) match | – | `Called-Station-Id =~ ":corp-ssid$"` |
| `=*` | Present | Attribute must exist (value ignored) | – | `Calling-Station-Id =* ""` |
| `!*` | Absent | Attribute must not exist | Remove from reply | `Framed-IP-Address !* ""` |
| `-=` | Remove | Remove matching instances | Remove matching instances | Rare; strip an inherited value |

**Why passwords must use `:=`:** with `==`, FreeRADIUS would compare the stored hash against a `Crypt-Password`
attribute *in the request*, which never exists, so the user could never log in. With `=`, a value set earlier would
win. `AttributePolicy` therefore rejects any password attribute that doesn't use `:=` (HTTP 400).

### Processing order: users, groups and `Fall-Through`

For each Access-Request, `rlm_sql` does the following:

1. Read `radcheck` for the user (`ORDER BY id`). If any comparison fails, the request is rejected.
2. Merge `radreply` for the user.
3. Walk the user's groups in ascending `radusergroup.priority`. For each group whose `radgroupcheck` comparisons
   match, merge its `radgroupreply` rows. **Then stop, unless that group's reply contains `Fall-Through = Yes`.**

> **Verified on 3.2.11:** a user in groups `ft-a` (priority 1, `Session-Timeout = 100`) and `ft-b` (priority 2,
> `Idle-Timeout = 200`) received only `Session-Timeout = 100`. After adding `Fall-Through = Yes` to `ft-a`'s reply
> rows, the reply contained both, and `ft-b`'s `Session-Timeout = 999` was correctly ignored because `=` does not
> overwrite.

Rules of thumb:

* Put shared policy on groups with `=`. Override per user in `radreply` with `:=`.
* If a user needs attributes from several groups, add `Fall-Through = Yes` (operator `=`) to the reply items of
  every group except the last.

### Worked example: VLAN by group

```text
radusergroup : alice        staff         priority 1
radgroupreply: staff        Tunnel-Type              =  VLAN
radgroupreply: staff        Tunnel-Medium-Type       =  IEEE-802
radgroupreply: staff        Tunnel-Private-Group-Id  =  120
radgroupcheck: staff        Simultaneous-Use         := 2
radreply     : alice        Framed-IP-Address        := 10.20.0.15
radcheck     : alice        SSHA2-512-Password       := <base64 hash+salt>
```

Result (verified with `radtest`): `Access-Accept` with `Framed-IP-Address = 10.20.0.15` and the VLAN attributes.
`Simultaneous-Use` is enforced by the `session { sql }` section against open `radacct` rows.

---

## 3. Password hashing strategy

### Goals

1. **No cleartext passwords at rest.** The `radcheck` API refuses `Cleartext-Password` and `User-Password` rows
   (`ras.radius.allow-cleartext=false`). Passwords can only be set through `POST /api/v1/users` or
   `PUT /api/v1/users/{username}/password`, which hash them.
2. **Native verification.** FreeRADIUS verifies every stored format with built-in modules (`rlm_pap`,
   `rlm_mschap`). No custom module, no `exec`, no app call during authentication.
3. **No forgotten credentials.** Changing a password deletes **every** password attribute of the user first. An old
   `NT-Password` left next to a new `Crypt-Password` would let the old password keep working over MS-CHAP.

### Supported schemes

All rows are written as `(username, <attribute>, ':=', <value>)`.

| `PasswordScheme` | radcheck attribute | Stored value | Verified by | Works with |
|---|---|---|---|---|
| `SSHA2_512` *(default)* | `SSHA2-512-Password` | `base64( SHA-512(password ‖ salt) ‖ salt )`, 16-byte random salt | `rlm_pap` (OpenSSL) | PAP, EAP-TTLS/PAP, EAP-GTC |
| `SSHA2_256` | `SSHA2-256-Password` | `base64( SHA-256(password ‖ salt) ‖ salt )` | `rlm_pap` | PAP, EAP-TTLS/PAP |
| `SHA512_CRYPT` | `Crypt-Password` | `$6$rounds=5000$<16-char salt>$<86-char hash>` (glibc SHA-512 crypt) | `rlm_pap` → `crypt(3)` | PAP, EAP-TTLS/PAP |
| `NT_PASSWORD` | `NT-Password` | `HEX( MD4( UTF-16LE(password) ) )` | `rlm_mschap`, `rlm_pap` | **MS-CHAPv1/v2, PEAP-MSCHAPv2**, PAP |

Set `"ntHash": true` (or the UI switch) to store `NT-Password` **in addition to** the chosen scheme.

### Choosing a scheme

* **PAP / EAP-TTLS-PAP only (VPNs, captive portals, most network gear logins):** use `SHA512_CRYPT` for the
  strongest offline resistance (iterated), or `SSHA2_512` for the lowest CPU cost per authentication (one hash).
  `ras.radius.crypt-rounds` trades the two off: every PAP authentication pays the rounds on the FreeRADIUS CPU.
* **Windows/Android/iOS enterprise Wi-Fi (PEAP-MSCHAPv2):** you **must** also store `NT-Password`. MS-CHAPv2 is a
  challenge/response protocol, and the server can only compute the response from the NT hash (or the cleartext).
  The NT hash is unsalted MD4 and is *password-equivalent* for MS-CHAP, so protect the database accordingly, or
  move to EAP-TLS (certificates, no passwords).
* **CHAP:** incompatible with any hash. It needs the cleartext. RAS rejects it by design; the `Auth-Type CHAP`
  section stays only so CHAP requests get a clear reject.

### Java implementation (`com.ras.service.RadiusPasswordHasher`)

```java
// SSHA2-512: digest(password || salt) followed by the salt, base64 encoded.
byte[] salt = new byte[16];
secureRandom.nextBytes(salt);
MessageDigest md = MessageDigest.getInstance("SHA-512");
md.update(password.getBytes(StandardCharsets.UTF_8));
md.update(salt);
byte[] digest = md.digest();                       // 64 bytes
byte[] combined = concat(digest, salt);            // 80 bytes
String value = Base64.getEncoder().encodeToString(combined);
// radcheck: alice | SSHA2-512-Password | := | <value>

// SHA-512 crypt: Apache Commons Codec's glibc-compatible implementation.
String cryptValue = Sha2Crypt.sha512Crypt(password.getBytes(UTF_8), "$6$rounds=5000$" + random16CharSalt);
// radcheck: bob | Crypt-Password | := | $6$rounds=5000$KN04bcy/OCG2rQgH$...

// NT-Password: MD4 over UTF-16LE, hex. The JDK has no public MD4, so com.ras.service.Md4 implements RFC 1320.
String nt = HexFormat.of().withUpperCase().formatHex(Md4.digest(password.getBytes(StandardCharsets.UTF_16LE)));
// radcheck: alice | NT-Password | := | 8846F7EAEE8FB117AD06BDD830B7586C   (for "password")
```

### How FreeRADIUS verifies each one

* `rlm_pap` "normalises" `SSHA2-512-Password` by base64-decoding it. The first 64 bytes are the digest and the
  remainder is the salt. It computes `SHA-512(User-Password ‖ salt)` and compares.
* For `Crypt-Password`, `rlm_pap` calls `crypt(User-Password, stored_value)`. The stored value carries the
  algorithm (`$6$`), the rounds and the salt, so the output equals the stored value only if the password matches.
* For `NT-Password`, `rlm_mschap` computes the MS-CHAPv2 NT-Response from the NT hash and the challenges and
  compares it with the client's. `rlm_pap` hashes the PAP password with MD4/UTF-16LE.

### Tests

`RadiusPasswordHasherTest` pins the formats to published vectors: RFC 1320 MD4 vectors, the well-known NT hash of
`password`, Drepper's SHA-crypt reference vector (`"Hello world!"` / `$6$saltstring`), plus a re-derivation of the
SSHA2 digest from the stored salt. The end-to-end `scripts/smoke-test.sh` then proves FreeRADIUS accepts each
format: PAP against `SSHA2-512-Password` and `Crypt-Password`, MS-CHAPv2 against `NT-Password`, and a reject for
MS-CHAPv2 when no NT hash is stored.

### Admin portal passwords

Admin accounts (`admin_user`) are completely separate from RADIUS users. They use Spring Security's
`DelegatingPasswordEncoder`, so they are stored as `{bcrypt}$2a$10$...`. The `{id}` prefix allows a future algorithm
upgrade without a flag day. The first admin is created at startup from `RAS_ADMIN_USERNAME` /
`RAS_ADMIN_PASSWORD` when the table is empty (safe with several nodes starting at once, thanks to the unique
index).

Roles: **ADMIN** (full read/write, can reveal NAS secrets) and **VIEWER** (read-only UI and `GET` API). To add a
viewer, insert a row with a BCrypt hash:

```bash
# Generate a BCrypt hash (htpasswd output uses $2y$, which Spring accepts as $2a$-compatible)
htpasswd -bnBC 10 "" 'Viewer-Passw0rd!' | tr -d ':\n' | sed 's/^\$2y/\$2a/'
mysql radius -e "INSERT INTO admin_user (username, password_hash, role) VALUES ('noc', '{bcrypt}<hash>', 'VIEWER');"
```

### NAS shared secrets

* RADIUS uses the shared secret as a **key**: it signs Response Authenticators and Message-Authenticator
  (HMAC-MD5) and obfuscates `User-Password`. FreeRADIUS therefore needs the **original value**, so `nas.secret`
  is stored as-is and **cannot be hashed**. Protect it instead:
  * The API never returns it. `NasResponse` only exposes `secretConfigured: true`. `GET /api/v1/nas/{id}/secret` is
    ADMIN-only and every call is logged.
  * The edit form never echoes it. Leaving it blank keeps the current value.
  * The `freeradius` DB account has `SELECT` on `nas` and nothing else on it. Restrict who can read the table, use
    TLS between FreeRADIUS and MySQL (the `tls {}` block in `mods-enabled/sql`), and encrypt backups.
  * Use long random secrets (the UI's generate button makes 32 characters). The column is `VARCHAR(60)`, and RAS
    enforces a minimum of 8.
* **BlastRADIUS (CVE-2024-3596):** `radiusd.conf` sets `security { require_message_authenticator = yes }` (the
  upstream 3.2.11 default). **SQL-loaded clients only inherit it because of
  `unlang { client_database_blastradius = yes }`.** In 3.2.11 that defaults to `no`, and SQL clients have no
  per-client column for it. We verified this: without the flag, a hand-crafted Access-Request lacking
  Message-Authenticator from a SQL-defined NAS was **accepted**; with it, the request was **dropped**. For a legacy
  device that cannot send Message-Authenticator, define it in `clients.conf` with
  `require_message_authenticator = no` instead of weakening the global setting.

---

## 4. Local setup & Docker deployment

### Prerequisites

* Docker Engine with the Compose v2 plugin (`docker compose version`)
* For building outside Docker: **JDK 21** and the bundled Maven wrapper (`./mvnw`). Spring Boot 4 needs Maven
  ≥ 3.6.3, and the wrapper downloads 3.9.9, so an older system Maven doesn't matter.

### 4.1 Start the whole stack

```bash
cp .env.example .env
# Edit .env: set strong values for MYSQL_ROOT_PASSWORD, DB_PASSWORD, RADIUS_DB_PASSWORD, RAS_ADMIN_PASSWORD.
# If 3306/8080/1812/1813 are taken on the host, change MYSQL_HOST_PORT / APP_HOST_PORT / RADIUS_*_PORT.

docker compose up -d --build
docker compose ps          # wait until all three are "healthy"
```

Startup order is enforced by health checks:

1. **mysql** — on first boot, runs `10-schema.sql` (= Flyway V1) and `20-freeradius-user.sh` (creates the
   least-privilege `freeradius` account).
2. **app** — Flyway baselines at V1 and applies V2/V3, creates the bootstrap admin, and becomes healthy on
   `/actuator/health`.
3. **freeradius** — starts only after the app is healthy, so the `nas` table exists for `read_clients`. It is
   healthy once it answers a Status-Server probe.

| URL / port | What |
|---|---|
| http://localhost:8080/admin | Web UI (log in with `RAS_ADMIN_USERNAME` / `RAS_ADMIN_PASSWORD`) |
| http://localhost:8080/swagger-ui.html | Swagger UI |
| http://localhost:8080/v3/api-docs | OpenAPI 3 JSON |
| http://localhost:8080/actuator/health | Health (liveness/readiness under `/actuator/health/{liveness,readiness}`) |
| UDP 1812 / 1813 | RADIUS auth / accounting |
| 127.0.0.1:3307 | MySQL (bound to localhost only) |

FreeRADIUS configuration is mounted read-only from `docker/freeradius/`:

| Host file | Container path | Purpose |
|---|---|---|
| `radiusd.conf` | `/etc/freeradius/radiusd.conf` | Main config, thread pool, BlastRADIUS settings |
| `clients.conf` | `/etc/freeradius/clients.conf` | **Only** the localhost health-check client |
| `mods-enabled/sql` | `/etc/freeradius/mods-enabled/sql` | `rlm_sql` + MySQL driver, pool, `read_clients = yes` |
| `sites-enabled/default` | `/etc/freeradius/sites-available/default` | Virtual server: `sql` in authorize/accounting/session/post-auth, no `files` |

> `read_clients = yes` is a setting of the **sql module**, not of `radiusd.conf`. It is set in `mods-enabled/sql`.

### 4.2 Run the end-to-end smoke test

```bash
scripts/smoke-test.sh
```

The script provisions a NAS for the Docker network's subnet, users with each hash scheme and a group through the
REST API. It then restarts FreeRADIUS so it loads the NAS, and runs `radtest`/`radclient` **from a separate
container** (so requests come from a real NAS address, not the localhost client). It checks PAP against SSHA2 and
crypt, MS-CHAPv2 against NT-Password, rejects, reply attribute merging, accounting start/stop and post-auth
logging. Expected result: `22 passed, 0 failed`. It is safe to re-run.

### 4.3 Test by hand with `radtest`

```bash
API=http://localhost:8080/api/v1; AUTH=admin:'<RAS_ADMIN_PASSWORD>'

# 1. Register the machine you will send requests from as a NAS. From the host through the published
#    port, the source address is the Docker bridge gateway, so register the compose subnet:
SUBNET=$(docker network inspect ras_default -f '{{(index .IPAM.Config 0).Subnet}}')
curl -u "$AUTH" -H 'Content-Type: application/json' -X POST $API/nas \
  -d "{\"nasname\":\"$SUBNET\",\"shortname\":\"lab\",\"secret\":\"Lab-Shared-Secret-123\"}"

# 2. Create a user (SSHA2-512 + NT hash so both PAP and MS-CHAPv2 work)
curl -u "$AUTH" -H 'Content-Type: application/json' -X POST $API/users \
  -d '{"username":"alice","password":"Alice-Passw0rd!","scheme":"SSHA2_512","ntHash":true}'

# 3. Load the new NAS (read_clients runs at startup only)
docker compose restart freeradius

# 4. Authenticate (radtest ships in the FreeRADIUS image)
docker run --rm --network ras_default --entrypoint radtest freeradius/freeradius-server:latest-3.2 \
  alice 'Alice-Passw0rd!' freeradius 0 Lab-Shared-Secret-123
#   Received Access-Accept ...

docker run --rm --network ras_default --entrypoint radtest freeradius/freeradius-server:latest-3.2 \
  -t mschap alice 'Alice-Passw0rd!' freeradius 0 Lab-Shared-Secret-123
#   Received Access-Accept ...   (MS-CHAPv2 against NT-Password)

# Quick test from inside the FreeRADIUS container via the localhost client in clients.conf:
docker compose exec freeradius radtest alice 'Alice-Passw0rd!' 127.0.0.1 0 testing123

# 5. Send accounting
printf 'User-Name = alice\nAcct-Status-Type = Start\nAcct-Session-Id = "s1"\nNAS-IP-Address = 10.0.0.1\nFramed-IP-Address = 10.20.0.15\n' | \
  docker run --rm -i --network ras_default --entrypoint radclient freeradius/freeradius-server:latest-3.2 \
  freeradius:1813 acct Lab-Shared-Secret-123
curl -u "$AUTH" "$API/radacct?online=true"
```

### 4.4 Debugging FreeRADIUS

```bash
docker compose logs -f freeradius                  # normal log (accept/reject lines)

# Full debug output (-X) in a throwaway container with the same config and network:
docker compose stop freeradius
docker compose run --rm --service-ports --entrypoint freeradius freeradius -X
```

Common issues:

| Symptom | Cause / fix |
|---|---|
| `Ignoring request to auth address * port 1812 ... from unknown client` | The source IP is not in `nas` (or FreeRADIUS was not restarted after adding it). |
| No reply at all | Wrong shared secret (RADIUS drops silently), or the request lacks Message-Authenticator (`require_message_authenticator = yes`). |
| `No "known good" password found for the user` | No password attribute in `radcheck` for that user, or it uses an operator other than `:=`. |
| MS-CHAP reject while PAP works | No `NT-Password` stored. Set the password again with `ntHash: true`. |
| FreeRADIUS fails at startup with duplicate client | The same address is in both `clients.conf` and `nas` (don't add `127.0.0.1` to `nas`). |
| Only some group attributes returned | Only the first matching group applies unless it has `Fall-Through = Yes` (see §2). |

### 4.5 Run the app without Docker

```bash
# MySQL 8 must be reachable; create the database and app user first:
mysql -uroot -p -e "CREATE DATABASE radius CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
                    CREATE USER 'ras'@'%' IDENTIFIED BY 'change-me'; GRANT ALL ON radius.* TO 'ras'@'%';"

export JAVA_HOME=/path/to/jdk-21
export DB_HOST=localhost DB_PORT=3306 DB_NAME=radius DB_USER=ras DB_PASSWORD=change-me
export RAS_ADMIN_PASSWORD='Admin-Passw0rd!'
./mvnw spring-boot:run          # Flyway creates every table (V1..V3) on the empty database
./mvnw test                      # unit tests
./mvnw package                   # target/radius-admin.jar
```

Then create the FreeRADIUS account with the same grants as `docker/mysql/init/20-freeradius-user.sh`, and copy the
files from `docker/freeradius/` into your raddb (`/etc/freeradius` on Debian/Ubuntu, `/etc/raddb` on RHEL, where the
daemon is `radiusd`), adjusting the paths in `radiusd.conf`.

### 4.6 Configuration reference (environment variables)

| Variable | Default | Meaning |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `radius` | MySQL location |
| `DB_USER` / `DB_PASSWORD` | `ras` / – | App account (owns the schema) |
| `DB_SSL_MODE` | `PREFERRED` | Connector/J `sslMode` (`VERIFY_IDENTITY` in production) |
| `DB_POOL_MAX` / `DB_POOL_MIN_IDLE` | `20` / `5` | HikariCP sizing |
| `RAS_ADMIN_USERNAME` / `RAS_ADMIN_PASSWORD` | `admin` / – | Bootstrap admin (only when `admin_user` is empty) |
| `RAS_DEFAULT_SCHEME` | `SSHA2_512` | Hash used when a request names none |
| `RAS_NT_HASH_DEFAULT` | `false` | Store NT-Password by default |
| `RAS_CRYPT_ROUNDS` | `5000` | SHA-512 crypt rounds |
| `CACHE_TYPE` | `caffeine` | `redis` for a shared cache (see §6) |
| `COOKIE_SECURE` | `false` | Set `true` behind HTTPS |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75 -XX:+UseG1GC` | JVM flags |

---

## 5. REST API reference

* **Base path:** `/api/v1`
* **Authentication:** HTTP Basic with an admin portal account. `GET` needs VIEWER or ADMIN; `POST`/`PUT`/`DELETE`
  need ADMIN.
* **Format:** JSON. Errors use RFC 9457 `application/problem+json`.
* **Pagination:** `?page=0&size=50&sort=field,asc|desc` (max `size` 500). Responses use this shape:

```json
{ "content": [ ... ], "page": 0, "size": 50, "totalElements": 123, "totalPages": 3 }
```

Interactive documentation: **`/swagger-ui.html`** (use the *Authorize* button for Basic auth).

### Endpoints

| Resource | Method & path | Notes |
|---|---|---|
| **NAS** | `GET /nas?q=` | Search by address, short name or description |
| | `GET /nas/{id}` | Secret omitted (`secretConfigured`) |
| | `GET /nas/{id}/secret` | ADMIN only; logged |
| | `POST /nas` | `secret` required; 409 on a duplicate address |
| | `PUT /nas/{id}` | Omit/blank `secret` to keep it |
| | `DELETE /nas/{id}` | |
| **Users** | `GET /users?q=&page=&size=` | Distinct usernames in `radcheck` |
| | `GET /users/{username}` | Checks, replies, groups; password values masked |
| | `POST /users` | Hashes the password, creates memberships |
| | `PUT /users/{username}/password` | Replaces all password attributes |
| | `DELETE /users/{username}` | Removes radcheck/radreply/radusergroup rows; keeps accounting |
| **radcheck** | `GET /radcheck?username=` · `GET/PUT/DELETE /radcheck/{id}` · `POST /radcheck` | Rejects cleartext; passwords must use `:=` |
| **radreply** | `GET /radreply?username=` · `GET/PUT/DELETE /radreply/{id}` · `POST /radreply` | Rejects password attributes |
| **Groups** | `GET /groups?q=` · `GET /groups/{groupname}` · `DELETE /groups/{groupname}` | Aggregate view / delete everything |
| **radgroupcheck** | `GET /radgroupcheck?groupname=` · `GET/PUT/DELETE /radgroupcheck/{id}` · `POST /radgroupcheck` | |
| **radgroupreply** | `GET /radgroupreply?groupname=` · `GET/PUT/DELETE /radgroupreply/{id}` · `POST /radgroupreply` | |
| **radusergroup** | `GET /radusergroup?q=` · `GET/PUT/DELETE /radusergroup/{id}` · `POST /radusergroup` | 409 on duplicate membership |
| **radacct** | `GET /radacct?username=&nasIp=&framedIp=&online=&from=&to=` · `GET /radacct/{id}` | Read-only; `username` is a prefix match; `from`/`to` ISO-8601 |
| **radpostauth** | `GET /radpostauth?username=&reply=&from=&to=` | Read-only; `reply=Access-Accept\|Access-Reject` |

### Examples

```bash
API=http://localhost:8080/api/v1
AUTH='admin:change-me-admin'
H='Content-Type: application/json'
```

**Create a NAS**

```bash
curl -u "$AUTH" -H "$H" -X POST $API/nas -d '{
  "nasname": "10.10.0.0/24",
  "shortname": "branch-switches",
  "type": "cisco",
  "secret": "k7Qw9zR2mVx4pL8sT1nB6yH3",
  "description": "Branch office access switches"
}'
```

```json
{"id":1,"nasname":"10.10.0.0/24","shortname":"branch-switches","type":"cisco","ports":null,
 "secretConfigured":true,"server":null,"communityConfigured":false,"description":"Branch office access switches"}
```

**Create a user (PEAP-capable) in two groups**

```bash
curl -u "$AUTH" -H "$H" -X POST $API/users -d '{
  "username": "alice",
  "password": "Alice-Passw0rd!",
  "scheme": "SSHA2_512",
  "ntHash": true,
  "groups": ["staff", "vpn"]
}'
```

```json
{"username":"alice","passwordAttributes":["SSHA2-512-Password","NT-Password"],
 "checks":[{"id":1,"username":"alice","attribute":"SSHA2-512-Password","op":":=","value":"********"},
           {"id":2,"username":"alice","attribute":"NT-Password","op":":=","value":"********"}],
 "replies":[],
 "groups":[{"id":1,"username":"alice","groupname":"staff","priority":1},
           {"id":2,"username":"alice","groupname":"vpn","priority":2}]}
```

**Change a password to SHA-512 crypt**

```bash
curl -u "$AUTH" -H "$H" -X PUT $API/users/alice/password \
  -d '{"password":"N3w-Passw0rd!","scheme":"SHA512_CRYPT","ntHash":false}'
```

**Group profile: VLAN 120, 1-hour sessions, max 2 sessions, continue to the next group**

```bash
for row in 'Tunnel-Type|=|VLAN' 'Tunnel-Medium-Type|=|IEEE-802' 'Tunnel-Private-Group-Id|=|120' \
           'Session-Timeout|=|3600' 'Fall-Through|=|Yes'; do
  IFS='|' read a o v <<<"$row"
  curl -s -u "$AUTH" -H "$H" -X POST $API/radgroupreply \
    -d "{\"groupname\":\"staff\",\"attribute\":\"$a\",\"op\":\"$o\",\"value\":\"$v\"}" -o /dev/null -w "%{http_code}\n"
done
curl -u "$AUTH" -H "$H" -X POST $API/radgroupcheck \
  -d '{"groupname":"staff","attribute":"Simultaneous-Use","op":":=","value":"2"}'
```

**User reply and check items**

```bash
curl -u "$AUTH" -H "$H" -X POST $API/radreply \
  -d '{"username":"alice","attribute":"Framed-IP-Address","op":":=","value":"10.20.0.15"}'
curl -u "$AUTH" -H "$H" -X POST $API/radcheck \
  -d '{"username":"alice","attribute":"Expiration","op":":=","value":"31 Dec 2027 23:59"}'
```

**Membership with explicit priority**

```bash
curl -u "$AUTH" -H "$H" -X POST $API/radusergroup -d '{"username":"bob","groupname":"staff","priority":1}'
```

**Logs**

```bash
curl -u "$AUTH" "$API/radacct?online=true&sort=acctstarttime,desc"
curl -u "$AUTH" "$API/radacct?username=alice&from=2026-12-01T00:00:00&to=2026-12-31T23:59:59"
curl -u "$AUTH" "$API/radpostauth?reply=Access-Reject&size=20"
```

### Error responses

```json
// 400 Bean Validation
{"title":"Validation failed","status":400,"detail":"One or more fields are invalid",
 "errors":{"nasname":"must be an IPv4/IPv6 address or CIDR network"}}

// 400 policy
{"title":"Invalid RADIUS data","status":400,
 "detail":"Cleartext-Password stores the password in cleartext. Use the user password endpoint, which hashes it.",
 "errors":{"attribute":"..."}}

// 404
{"title":"Not Found","status":404,"detail":"User 'nobody' not found"}

// 409
{"title":"Conflict","status":409,"detail":"A NAS with address 10.10.0.0/24 already exists"}
```

`401` means missing or invalid credentials; `403` means the role is not allowed (e.g. a VIEWER calling `DELETE`).

---

## 6. Scaling & high availability

### 6.1 Stateless Spring Boot nodes

* **API:** HTTP Basic + `STATELESS` session policy, so no server state exists between calls.
* **Web UI:** sessions (login and flash messages) are stored in MySQL by **Spring Session JDBC**
  (`SPRING_SESSION*` tables, expired rows purged every 5 minutes). Any node can serve any request, so the load
  balancer needs **no sticky sessions**. For very high UI traffic, switch to Spring Session Redis.
* **Health:** `/actuator/health/liveness` and `/actuator/health/readiness` for Kubernetes probes or load balancer
  checks. `server.shutdown=graceful` drains in-flight requests.
* **Proxies:** `server.forward-headers-strategy=framework` trusts `X-Forwarded-*`. Set `COOKIE_SECURE=true` behind
  HTTPS.
* **Concurrency:** virtual threads (`spring.threads.virtual.enabled=true`) keep blocking JDBC calls cheap.
* **Migrations:** Flyway takes a database lock, so starting several nodes at once is safe. Only one applies each
  migration.

### 6.2 Caching

`@Cacheable` covers the admin-side reads that are repeated most: NAS by id (`nas`), group detail (`groups`) and the
group-name list (`groupNames`). Every write evicts them (`@CacheEvict`).

* **Default — Caffeine (per node):** `maximumSize=10000, expireAfterWrite=60s`. Another node may show data up to
  60 s old after a write elsewhere. That's acceptable for an admin UI, and FreeRADIUS is never affected (it reads
  MySQL directly).
* **Shared — Redis:** add `org.springframework.boot:spring-boot-starter-data-redis`, then set `CACHE_TYPE=redis`
  and `spring.data.redis.host`. Evictions then apply cluster-wide, and every cached DTO is already `Serializable`.

### 6.3 Connection pools and MySQL capacity

Budget connections explicitly. The sum must stay below `max_connections` (500 in `docker/mysql/conf.d/ras.cnf`):

```
FreeRADIUS nodes × sql.pool.max (64)  +  app nodes × DB_POOL_MAX (20)  +  replication/admin headroom
e.g.  4 × 64 + 3 × 20 + 40 = 356
```

* **HikariCP** (`application.yml`): small pool (admin traffic is light), `max-lifetime` 9 min (below MySQL
  `wait_timeout` 10 min and typical LB idle timeouts), `keepalive-time` 2 min, plus the Connector/J
  prepared-statement and batching settings the HikariCP authors recommend.
* **FreeRADIUS `pool {}`** is sized from the thread pool (`max = ${thread[pool].max_servers}`), so a worker never
  waits for a connection.
* **InnoDB:** give `innodb_buffer_pool_size` 50–70% of RAM on a dedicated host, so `radcheck`/`radusergroup`
  lookups are served from memory. `innodb_flush_log_at_trx_commit=1` keeps accounting fully durable; `2` trades up
  to ~1 s of accounting writes on an OS crash for throughput.

### 6.4 MySQL replication & read replicas

`ras.cnf` already enables binlogs and GTIDs (`log_bin`, `gtid_mode=ON`, `enforce_gtid_consistency=ON`), so
replicas can be attached with `CHANGE REPLICATION SOURCE TO ... SOURCE_AUTO_POSITION=1`. Give each server a unique
`server-id`.

Split FreeRADIUS reads from writes with **two sql module instances**:

```text
# mods-enabled/sql_read  — authorize from a nearby replica
sql sql_read {
    dialect = "mysql"
    driver = "rlm_sql_mysql"
    server = "mysql-replica.internal"
    ... same tables, pool, login as mods-enabled/sql ...
    read_clients = yes
    client_table = "nas"
    $INCLUDE ${modconfdir}/sql/main/${dialect}/queries.conf
}

# mods-enabled/sql (rename the instance to sql_write) — accounting/post-auth to the primary
sql sql_write {
    server = "mysql-primary.internal"
    read_clients = no
    ...
}
```

```text
# sites-enabled/default
authorize  { ... redundant { sql_read  sql_write } ... }   # fall back to the primary if the replica is down
accounting { sql_write }
session    { sql_write }    # Simultaneous-Use must see fresh radacct rows: never read it from a lagging replica
post-auth  { ... sql_write ... }
```

Replication lag only delays *new* users and password changes by the lag. For primary failover, put a VIP
(keepalived), ProxySQL or MySQL Router in front of the primary so FreeRADIUS and the app use one stable hostname.
The app always writes, so point it at the primary or router.

### 6.5 Making accounting survive database outages

With `accounting { sql }`, a MySQL outage turns into accounting failures, and the NAS retransmits and eventually
drops records. For guaranteed delivery, use the stock **buffered-sql** pattern:

1. In `accounting {}`, replace `sql` with a `detail` module instance that appends each packet to a local spool file
   (e.g. `${radacctdir}/detail-buffer`). A local disk write always succeeds quickly.
2. Enable `sites-available/buffered-sql`. It reads that file and calls `sql`, retrying until MySQL accepts, then
   removes processed entries.

### 6.6 FreeRADIUS load balancing

* **Preferred:** configure **two or more RADIUS servers on every NAS** (primary/secondary or round-robin). Every
  NAS supports this, and it needs no extra infrastructure. All FreeRADIUS nodes are identical, because their state
  lives in MySQL.
* **UDP load balancer (LVS/IPVS, F5, NGINX stream, cloud NLB):** possible, with two caveats:
  * **EAP is multi-round.** PEAP/TTLS conversations carry a `State` attribute and FreeRADIUS keeps the EAP session
    in memory, so every packet of one conversation must reach the same backend. Balance on source IP + source port
    (or use the NAS's own failover).
  * **Source IP must be preserved.** FreeRADIUS identifies the client (and its secret) by source address. Use direct
    server return / transparent mode, or register the balancer's address as the NAS.
* **NAS changes need a restart:** `read_clients` loads `nas` at startup. Roll restarts across nodes
  (`docker compose restart freeradius`, or a rolling deployment) after adding devices. A restart takes about a
  second and NAS retransmissions cover it. Alternatively, use FreeRADIUS *dynamic clients*
  (`sites-available/dynamic-clients`) to look clients up on first contact.

### 6.7 Data growth and retention

* **radpostauth** grows with every authentication. Purge on a schedule, in batches to avoid long locks:

  ```sql
  DELETE FROM radpostauth WHERE authdate < NOW() - INTERVAL 90 DAY LIMIT 10000;   -- repeat until 0 rows
  ```

* **radacct**: archive closed sessions older than your retention period to `radacct_archive` (same DDL) and
  delete them in batches. MySQL partitioning is awkward here because every unique key (`radacctid`,
  `acctuniqueid`) would have to include the partitioning column.
* **Stale sessions:** if a NAS reboots without sending Accounting-On, its sessions stay "online". Close those whose
  `acctupdatetime` is older than about 2–3 interim intervals:

  ```sql
  UPDATE radacct SET acctstoptime = acctupdatetime, acctterminatecause = 'Stale-Session'
  WHERE acctstoptime IS NULL AND acctupdatetime < NOW() - INTERVAL 30 MINUTE;
  ```

### 6.8 Production checklist

- [ ] Strong unique values for every secret in `.env`; `.env` never committed
- [ ] HTTPS in front of the app; `COOKIE_SECURE=true`
- [ ] `DB_SSL_MODE=VERIFY_IDENTITY` and the `tls {}` block in `mods-enabled/sql`
- [ ] Disable Swagger in production if it shouldn't be public: `springdoc.api-docs.enabled=false`,
      `springdoc.swagger-ui.enabled=false`
- [ ] Don't publish MySQL's port beyond localhost / the private network
- [ ] Uncomment `user = freerad` / `group = freerad` in `radiusd.conf` to drop root after binding ports
- [ ] Raise `RAS_CRYPT_ROUNDS` if CPU allows (measure PAP latency under load first)
- [ ] Every NAS sends Message-Authenticator (`require_message_authenticator = yes` stays on)
- [ ] Backups (`mysqldump --single-transaction` or Percona XtraBackup) are encrypted, since they contain NAS
      secrets and NT hashes
- [ ] Retention jobs for `radpostauth` / `radacct`

---

## 7. Project layout

```
radius/
├── pom.xml                         Spring Boot 4.2, Java 21
├── mvnw, .mvn/                     Maven wrapper (Maven 3.9.9)
├── Dockerfile                      Multi-stage build, layered jar, non-root runtime
├── docker-compose.yml              mysql + app + freeradius with health-gated startup
├── .env.example                    All secrets and host ports
├── docker/
│   ├── mysql/conf.d/ras.cnf        InnoDB tuning, GTID replication readiness
│   ├── mysql/init/20-freeradius-user.sh   Least-privilege FreeRADIUS account
│   └── freeradius/
│       ├── radiusd.conf            Main config + BlastRADIUS settings
│       ├── clients.conf            localhost health-check client only
│       ├── mods-enabled/sql        rlm_sql + rlm_sql_mysql, read_clients = yes
│       └── sites-enabled/default   SQL-backed virtual server
├── scripts/smoke-test.sh           22-check end-to-end test against a running stack
└── src/main/
    ├── java/com/ras/
    │   ├── RasApplication.java
    │   ├── config/        SecurityConfig, CacheConfig, OpenApiConfig, RasProperties
    │   ├── entity/        Nas, RadCheck, RadReply, RadGroupCheck, RadGroupReply, RadUserGroup,
    │   │                  RadAcct, RadPostAuth (read-only), AdminUser, RadiusOperator (+ converter)
    │   ├── repository/    Spring Data JPA repositories (pagination, specifications)
    │   ├── dto/           Request/response records (Jakarta Validation), web form beans
    │   ├── service/       RadiusPasswordHasher, Md4, AttributePolicy, NasService, RadiusUserService,
    │   │                  UserAttributeService, GroupService, UserGroupService, AccountingService,
    │   │                  PostAuthService, DashboardService, AdminUserDetailsService, AdminBootstrapService
    │   ├── controller/api/   /api/v1/** REST controllers
    │   ├── controller/web/   /admin/** Thymeleaf controllers
    │   └── exception/     GlobalApiExceptionHandler (problem+json), WebExceptionHandler
    └── resources/
        ├── application.yml
        ├── db/migration/  V1 FreeRADIUS schema, V2 admin users, V3 Spring Session
        ├── templates/     layout fragments, login, dashboard, nas/, users/, groups/, attributes/,
        │                  accounting/, postauth/, error/
        └── static/        css/app.css (Material 3 theme), js/app.js (CSP-safe, no inline JS)
```

---

## 8. Behaviors verified against FreeRADIUS 3.2.11

Everything below was checked against the real `freeradius/freeradius-server:latest-3.2` image (3.2.11) with
MySQL 8.4. Each item is either something easy to get wrong or something the configuration depends on.

| Behavior | Consequence in this project |
|---|---|
| `rlm_sql`'s `generate_sql_clients` reads only `id, nasname, shortname, type, secret, server` | No per-NAS BlastRADIUS columns in `nas`; the global settings apply to every SQL client |
| SQL clients ignore the global `require_message_authenticator` unless `unlang { client_database_blastradius = yes }` | Set in `radiusd.conf`; verified that a request without Message-Authenticator is dropped |
| `radtest`/`radclient` 3.2.x always add Message-Authenticator | Use a raw packet (as we did) to test the "missing Message-Authenticator" path |
| Only the first matching group applies unless its reply contains `Fall-Through = Yes` | Documented in §2 and in the UI |
| The stock post-auth query logs `User-Password` into `radpostauth.pass` | `post-auth` strips the password attributes before `sql`; verified `pass` stays empty |
| `read_clients` runs once at startup; a HUP does not reload SQL clients | The UI and API remind you to restart FreeRADIUS after NAS changes |
| The stock 3.2.11 `radiusd.conf` defaults `require_message_authenticator = yes` | Kept (secure default); the localhost client opts out for in-container `radtest` |
