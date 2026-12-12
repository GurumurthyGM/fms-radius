-- =====================================================================
-- FreeRADIUS 3.2.x standard MySQL schema, tuned for MySQL 8.x (InnoDB, utf8mb4)
--
-- This file is the single source of truth for the RADIUS tables:
--   * Flyway applies it as migration V1 on a fresh database.
--   * docker-compose mounts it into /docker-entrypoint-initdb.d so MySQL
--     creates the tables on first boot (Flyway then baselines at V1).
--
-- Column names and types follow raddb/mods-config/sql/main/mysql/schema.sql
-- exactly, because the stock queries.conf shipped with FreeRADIUS references
-- them by name. Extra indexes are additive and safe.
-- =====================================================================

-- ---------------------------------------------------------------------
-- radacct: accounting records (Start / Interim-Update / Stop).
-- Highest write volume in the system: every interim update is an UPDATE
-- keyed on acctuniqueid, so that UNIQUE index is critical.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radacct (
  radacctid           BIGINT(21) NOT NULL AUTO_INCREMENT,
  acctsessionid       VARCHAR(64) NOT NULL DEFAULT '',
  acctuniqueid        VARCHAR(32) NOT NULL DEFAULT '',
  username            VARCHAR(64) NOT NULL DEFAULT '',
  realm               VARCHAR(64) DEFAULT '',
  nasipaddress        VARCHAR(15) NOT NULL DEFAULT '',
  nasportid           VARCHAR(32) DEFAULT NULL,
  nasporttype         VARCHAR(32) DEFAULT NULL,
  acctstarttime       DATETIME NULL DEFAULT NULL,
  acctupdatetime      DATETIME NULL DEFAULT NULL,
  acctstoptime        DATETIME NULL DEFAULT NULL,
  acctinterval        INT(12) DEFAULT NULL,
  acctsessiontime     INT(12) UNSIGNED DEFAULT NULL,
  acctauthentic       VARCHAR(32) DEFAULT NULL,
  connectinfo_start   VARCHAR(128) DEFAULT NULL,
  connectinfo_stop    VARCHAR(128) DEFAULT NULL,
  acctinputoctets     BIGINT(20) DEFAULT NULL,
  acctoutputoctets    BIGINT(20) DEFAULT NULL,
  calledstationid     VARCHAR(50) NOT NULL DEFAULT '',
  callingstationid    VARCHAR(50) NOT NULL DEFAULT '',
  acctterminatecause  VARCHAR(32) NOT NULL DEFAULT '',
  servicetype         VARCHAR(32) DEFAULT NULL,
  framedprotocol      VARCHAR(32) DEFAULT NULL,
  framedipaddress     VARCHAR(15) NOT NULL DEFAULT '',
  framedipv6address   VARCHAR(45) NOT NULL DEFAULT '',
  framedipv6prefix    VARCHAR(45) NOT NULL DEFAULT '',
  framedinterfaceid   VARCHAR(44) NOT NULL DEFAULT '',
  delegatedipv6prefix VARCHAR(45) NOT NULL DEFAULT '',
  class               VARCHAR(64) DEFAULT NULL,
  PRIMARY KEY (radacctid),
  UNIQUE KEY acctuniqueid (acctuniqueid),
  KEY username (username),
  KEY framedipaddress (framedipaddress),
  KEY framedipv6address (framedipv6address),
  KEY framedipv6prefix (framedipv6prefix),
  KEY framedinterfaceid (framedinterfaceid),
  KEY delegatedipv6prefix (delegatedipv6prefix),
  KEY acctsessionid (acctsessionid),
  KEY acctsessiontime (acctsessiontime),
  KEY acctstarttime (acctstarttime),
  KEY acctinterval (acctinterval),
  KEY acctstoptime (acctstoptime),
  KEY nasipaddress (nasipaddress),
  KEY class (class),
  -- Additive: "who is online" (acctstoptime IS NULL) per NAS, used by the
  -- dashboard and by the accounting-on/off bulk-close query.
  KEY idx_radacct_open_sessions (acctstoptime, nasipaddress),
  -- Additive: per-user session history ordered by start time.
  KEY idx_radacct_user_start (username, acctstarttime)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radcheck: per-user CHECK items. rlm_sql's authorize_check_query reads
-- these on every Access-Request: WHERE username = ? ORDER BY id.
-- Password attributes (Crypt-Password, SSHA2-512-Password, NT-Password...)
-- live here with the ':=' operator.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radcheck (
  id        INT(11) UNSIGNED NOT NULL AUTO_INCREMENT,
  username  VARCHAR(64) NOT NULL DEFAULT '',
  attribute VARCHAR(64) NOT NULL DEFAULT '',
  op        CHAR(2) NOT NULL DEFAULT '==',
  value     VARCHAR(253) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  KEY username (username(32))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radgroupcheck: group-level CHECK items (e.g. Simultaneous-Use, Auth-Type).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radgroupcheck (
  id        INT(11) UNSIGNED NOT NULL AUTO_INCREMENT,
  groupname VARCHAR(64) NOT NULL DEFAULT '',
  attribute VARCHAR(64) NOT NULL DEFAULT '',
  op        CHAR(2) NOT NULL DEFAULT '==',
  value     VARCHAR(253) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  KEY groupname (groupname(32))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radgroupreply: group-level REPLY items (VLANs, rate limits, timeouts).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radgroupreply (
  id        INT(11) UNSIGNED NOT NULL AUTO_INCREMENT,
  groupname VARCHAR(64) NOT NULL DEFAULT '',
  attribute VARCHAR(64) NOT NULL DEFAULT '',
  op        CHAR(2) NOT NULL DEFAULT '=',
  value     VARCHAR(253) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  KEY groupname (groupname(32))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radreply: per-user REPLY items returned in Access-Accept.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radreply (
  id        INT(11) UNSIGNED NOT NULL AUTO_INCREMENT,
  username  VARCHAR(64) NOT NULL DEFAULT '',
  attribute VARCHAR(64) NOT NULL DEFAULT '',
  op        CHAR(2) NOT NULL DEFAULT '=',
  value     VARCHAR(253) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  KEY username (username(32))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radusergroup: user -> group membership. FreeRADIUS processes groups in
-- ascending priority order (group_membership_query ORDER BY priority).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radusergroup (
  id        INT(11) UNSIGNED NOT NULL AUTO_INCREMENT,
  username  VARCHAR(64) NOT NULL DEFAULT '',
  groupname VARCHAR(64) NOT NULL DEFAULT '',
  priority  INT(11) NOT NULL DEFAULT '1',
  PRIMARY KEY (id),
  KEY username (username(32)),
  -- Additive: reverse lookup "members of group X" for the admin UI.
  KEY idx_radusergroup_group (groupname(32))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- radpostauth: one row per Access-Accept / Access-Reject (post-auth log).
-- NOTE: the stock query logs the submitted password in 'pass'. Our
-- sites-enabled/default strips User-Password/CHAP-Password before the
-- sql module runs in post-auth, so this column stays empty.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS radpostauth (
  id       INT(11) NOT NULL AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL DEFAULT '',
  pass     VARCHAR(64) NOT NULL DEFAULT '',
  reply    VARCHAR(32) NOT NULL DEFAULT '',
  authdate TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  class    VARCHAR(64) DEFAULT NULL,
  PRIMARY KEY (id),
  KEY username (username),
  KEY class (class),
  -- Additive: time-ordered log browsing and retention purges.
  KEY idx_radpostauth_authdate (authdate)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- nas: RADIUS clients. Loaded by rlm_sql at startup when the sql module
-- has read_clients = yes (client_query in queries.conf reads id, nasname,
-- shortname, type, secret, server). SQL clients inherit the BlastRADIUS
-- settings (require_message_authenticator / limit_proxy_state) from the
-- global security section of radiusd.conf: in 3.2.x they cannot be set
-- per client from SQL.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS nas (
  id                INT(10) NOT NULL AUTO_INCREMENT,
  nasname           VARCHAR(128) NOT NULL,
  shortname         VARCHAR(32),
  type              VARCHAR(30) DEFAULT 'other',
  ports             INT(5),
  secret            VARCHAR(60) DEFAULT 'secret' NOT NULL,
  server            VARCHAR(64),
  community         VARCHAR(50),
  description       VARCHAR(200) DEFAULT 'RADIUS Client',
  PRIMARY KEY (id),
  -- Additive: FreeRADIUS refuses duplicate client IPs, enforce it in SQL too.
  UNIQUE KEY uk_nas_nasname (nasname)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
