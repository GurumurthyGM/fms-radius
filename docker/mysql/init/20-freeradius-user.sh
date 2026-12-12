#!/bin/bash
# ---------------------------------------------------------------------------
# Runs once, on the first start of an empty MySQL data volume, after
# 10-schema.sql (the Flyway V1 migration mounted from src/main/resources).
#
# Creates the least-privilege account FreeRADIUS uses. FreeRADIUS never
# needs to modify users, groups or NAS clients -- only the Spring Boot app
# (MYSQL_USER, which owns the database) does that.
#
# This file is *sourced* by the mysql image entrypoint, so it must not call
# "exit" or change shell options.
# ---------------------------------------------------------------------------

echo "[ras-init] creating FreeRADIUS database account '${RADIUS_DB_USER}'"

mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER IF NOT EXISTS '${RADIUS_DB_USER}'@'%' IDENTIFIED BY '${RADIUS_DB_PASSWORD}';

-- authorize: read user/group check+reply items and memberships
GRANT SELECT ON \`${MYSQL_DATABASE}\`.radcheck      TO '${RADIUS_DB_USER}'@'%';
GRANT SELECT ON \`${MYSQL_DATABASE}\`.radreply      TO '${RADIUS_DB_USER}'@'%';
GRANT SELECT ON \`${MYSQL_DATABASE}\`.radgroupcheck TO '${RADIUS_DB_USER}'@'%';
GRANT SELECT ON \`${MYSQL_DATABASE}\`.radgroupreply TO '${RADIUS_DB_USER}'@'%';
GRANT SELECT ON \`${MYSQL_DATABASE}\`.radusergroup  TO '${RADIUS_DB_USER}'@'%';

-- read_clients: load NAS definitions (including shared secrets)
GRANT SELECT ON \`${MYSQL_DATABASE}\`.nas           TO '${RADIUS_DB_USER}'@'%';

-- accounting + Simultaneous-Use checks
GRANT SELECT, INSERT, UPDATE ON \`${MYSQL_DATABASE}\`.radacct TO '${RADIUS_DB_USER}'@'%';

-- post-auth logging
GRANT INSERT ON \`${MYSQL_DATABASE}\`.radpostauth   TO '${RADIUS_DB_USER}'@'%';

FLUSH PRIVILEGES;
SQL
