#!/usr/bin/env bash
# shellcheck disable=SC2016 # Go templates for docker inspect use $ literally
#
# Upgrades a Finanzminister app container that was started with plain `docker run`
# (app and database in separate containers, no Docker Compose).
#
# Steps:
#   1. Read the current app container's settings via `docker inspect`
#      (environment, ports, networks, volumes, restart policy, extra hosts, memory limit).
#   2. Pull the new image (tag "latest" by default; "-mysql" is appended for MySQL setups).
#   3. Stop the app container and back up the database (pg_dump / mysqldump).
#   4. Keep the old container under "<name>-pre-upgrade" and start a new one with the same
#      settings and the new image. Flyway migrates the database at startup.
#   5. Wait until the app has started and /q/health/ready answers.
#   6. On failure: remove the new container, restore the backup if Flyway changed the
#      schema, and start the old container again.
#
# Works with the bash 3.2 that ships with macOS; needs only docker (curl is optional).
# Run with --help for options.

set -euo pipefail

readonly DEFAULT_IMAGE_REPO="ghcr.io/kolka213/finanzminister"
readonly OLD_SUFFIX="-pre-upgrade"

APP_CONTAINER=""
DB_CONTAINER=""
TAG="latest"
IMAGE_REPO=""
BACKUP_DIR="./backups"
TIMEOUT=180
SKIP_BACKUP=false
KEEP_OLD=false
FORCE=false
ASSUME_YES=false

# State used by the rollback handler.
PHASE="prepare"
OLD_CONTAINER=""
BACKUP_FILE=""
SCHEMA_BEFORE=""
WORK_DIR=""

usage() {
  cat <<'EOF'
Usage: scripts/upgrade.sh [options]

Upgrades the Finanzminister app container to a new image, keeping all docker run settings.

Options:
  -a, --app NAME         App container (default: the only running Finanzminister container)
  -d, --db NAME          Database container (default: the host from DB_URL if it is a
                         container, otherwise the only running postgres/mysql container)
  -t, --tag TAG          Image tag to upgrade to (default: latest). For MySQL images the
                         "-mysql" suffix is added automatically, e.g. 3.2.0 -> 3.2.0-mysql
  -i, --image REPO       Image repository (default: repository of the current image)
  -b, --backup-dir DIR   Where to write the database backup (default: ./backups)
      --timeout SECONDS  How long to wait for the new container to become ready (default: 180)
      --skip-backup      Do not back up the database (no automatic restore on failure)
      --keep-old         Keep the old container (stopped, as <name>-pre-upgrade) after success
      --force            Recreate the container even if the image did not change
  -y, --yes              Do not ask for confirmation
  -h, --help             Show this help
EOF
}

log() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }
warn() { printf '\033[1;33mWarning:\033[0m %s\n' "$*" >&2; }
die() {
  printf '\033[1;31mError:\033[0m %s\n' "$*" >&2
  exit 1
}

while [ $# -gt 0 ]; do
  case "$1" in
    -a | --app) APP_CONTAINER="${2:?--app needs a value}"; shift 2 ;;
    -d | --db) DB_CONTAINER="${2:?--db needs a value}"; shift 2 ;;
    -t | --tag) TAG="${2:?--tag needs a value}"; shift 2 ;;
    -i | --image) IMAGE_REPO="${2:?--image needs a value}"; shift 2 ;;
    -b | --backup-dir) BACKUP_DIR="${2:?--backup-dir needs a value}"; shift 2 ;;
    --timeout) TIMEOUT="${2:?--timeout needs a value}"; shift 2 ;;
    --skip-backup) SKIP_BACKUP=true; shift ;;
    --keep-old) KEEP_OLD=true; shift ;;
    --force) FORCE=true; shift ;;
    -y | --yes) ASSUME_YES=true; shift ;;
    -h | --help) usage; exit 0 ;;
    *) usage >&2; die "Unknown option: $1" ;;
  esac
done

case "${TIMEOUT}" in
  '' | *[!0-9]*) die "--timeout must be a number of seconds" ;;
esac

command -v docker > /dev/null 2>&1 || die "docker not found"
docker info > /dev/null 2>&1 || die "Docker is not running"

WORK_DIR="$(mktemp -d)"

# --- Helpers ---------------------------------------------------------------------------

# Prints the value of an environment variable (NAME=value lines on stdin).
env_value() {
  grep -m 1 "^$1=" | cut -d= -f2- || true
}

container_exists() {
  docker container inspect "$1" > /dev/null 2>&1
}

# Runs a query in the database container and prints the single result value.
db_query() {
  if [ "${DB_KIND}" = "mysql" ]; then
    docker exec -e MYSQL_PWD="${DB_PASSWORD}" "${DB_CONTAINER}" \
      mysql -u "${DB_USER}" -N -B -e "$1" "${DB_NAME}"
  else
    docker exec -e PGPASSWORD="${DB_PASSWORD}" "${DB_CONTAINER}" \
      psql -U "${DB_USER}" -d "${DB_NAME}" -t -A -c "$1"
  fi
}

# Number of rows in Flyway's history table, used to see whether the new version migrated.
schema_state() {
  db_query "SELECT COUNT(*) FROM flyway_schema_history" 2> /dev/null || echo "unknown"
}

backup_database() {
  if [ "${DB_KIND}" = "mysql" ]; then
    docker exec -e MYSQL_PWD="${DB_PASSWORD}" "${DB_CONTAINER}" \
      mysqldump -u "${DB_USER}" --single-transaction --no-tablespaces "${DB_NAME}"
  else
    docker exec -e PGPASSWORD="${DB_PASSWORD}" "${DB_CONTAINER}" \
      pg_dump -U "${DB_USER}" -d "${DB_NAME}" --no-owner
  fi
}

restore_database() {
  if [ "${DB_KIND}" = "mysql" ]; then
    # Drop all tables first, so tables added by the failed migration go too.
    local tables
    tables="$(db_query "SET SESSION group_concat_max_len = 65535;
      SELECT GROUP_CONCAT(CONCAT('\`', table_name, '\`')) FROM information_schema.tables WHERE table_schema = DATABASE()")"
    { [ -z "${tables}" ] || [ "${tables}" = "NULL" ] \
      || echo "SET FOREIGN_KEY_CHECKS = 0; DROP TABLE IF EXISTS ${tables}; SET FOREIGN_KEY_CHECKS = 1;"
      cat "${BACKUP_FILE}"; } \
      | docker exec -i -e MYSQL_PWD="${DB_PASSWORD}" "${DB_CONTAINER}" \
        mysql -u "${DB_USER}" "${DB_NAME}"
  else
    # Recreate the schema in one transaction, so tables added by the failed migration go too.
    { echo 'SET client_min_messages = warning; DROP SCHEMA public CASCADE; CREATE SCHEMA public;' && cat "${BACKUP_FILE}"; } \
      | docker exec -i -e PGPASSWORD="${DB_PASSWORD}" "${DB_CONTAINER}" \
        psql -q -1 -v ON_ERROR_STOP=1 -U "${DB_USER}" -d "${DB_NAME}" > /dev/null
  fi
}

# Brings the old container back after a failed upgrade.
rollback() {
  trap - EXIT INT TERM
  set +e
  warn "Upgrade failed, rolling back to ${OLD_IMAGE_REF}"
  if container_exists "${APP_CONTAINER}" && [ "${PHASE}" = "started" ]; then
    echo "----- last log lines of the new container -----" >&2
    docker logs --tail 40 "${APP_CONTAINER}" >&2
    echo "------------------------------------------------" >&2
    docker rm -f "${APP_CONTAINER}" > /dev/null
  fi
  if [ -n "${BACKUP_FILE}" ]; then
    local schema_after
    schema_after="$(schema_state)"
    if [ "${schema_after}" != "${SCHEMA_BEFORE}" ]; then
      log "Database schema changed (${SCHEMA_BEFORE} -> ${schema_after} migrations), restoring ${BACKUP_FILE}"
      restore_database || warn "Restore failed, restore ${BACKUP_FILE} manually"
    fi
  fi
  if [ -n "${OLD_CONTAINER}" ] && container_exists "${OLD_CONTAINER}"; then
    docker rename "${OLD_CONTAINER}" "${APP_CONTAINER}"
  fi
  if container_exists "${APP_CONTAINER}"; then
    docker start "${APP_CONTAINER}" > /dev/null && log "Old container ${APP_CONTAINER} is running again"
  fi
  rm -rf "${WORK_DIR}"
  exit 1
}

on_exit() {
  local status=$?
  if [ "${status}" -ne 0 ] && [ "${PHASE}" != "prepare" ] && [ "${PHASE}" != "done" ]; then
    rollback
  fi
  rm -rf "${WORK_DIR}"
}
trap on_exit EXIT
trap 'exit 130' INT TERM

# --- 1. Find the containers and read the current configuration -------------------------

if [ -z "${APP_CONTAINER}" ]; then
  candidates="$(docker ps --format '{{.Names}}|{{.Image}}' | awk -F'|' 'tolower($2) ~ /finanzminister/ { print $1 }')"
  [ -n "${candidates}" ] || die "No running Finanzminister container found, pass it with --app NAME"
  [ "$(printf '%s\n' "${candidates}" | wc -l | tr -d ' ')" -eq 1 ] \
    || die "Several candidates found ($(printf "%s " ${candidates})), pass one with --app NAME"
  APP_CONTAINER="${candidates}"
fi
container_exists "${APP_CONTAINER}" || die "Container ${APP_CONTAINER} not found"
OLD_CONTAINER="${APP_CONTAINER}${OLD_SUFFIX}"
container_exists "${OLD_CONTAINER}" \
  && die "${OLD_CONTAINER} exists from an earlier upgrade, remove it first: docker rm ${OLD_CONTAINER}"

inspect() { docker container inspect --format "$1" "${APP_CONTAINER}"; }

OLD_IMAGE_REF="$(inspect '{{.Config.Image}}')"
OLD_IMAGE_ID="$(inspect '{{.Image}}')"

# Environment: only variables set with -e, not the ones baked into the image.
inspect '{{range .Config.Env}}{{println .}}{{end}}' | grep -v '^$' > "${WORK_DIR}/env" || true
docker image inspect --format '{{range .Config.Env}}{{println .}}{{end}}' "${OLD_IMAGE_ID}" \
  | grep -v '^$' > "${WORK_DIR}/image-env" || true
grep -Fxv -f "${WORK_DIR}/image-env" "${WORK_DIR}/env" > "${WORK_DIR}/run-env" || true

DB_URL="$(env_value DB_URL < "${WORK_DIR}/env")"
[ -n "${DB_URL}" ] || DB_URL="$(env_value QUARKUS_DATASOURCE_JDBC_URL < "${WORK_DIR}/env")"
DB_USER="$(env_value DB_USER < "${WORK_DIR}/env")"
[ -n "${DB_USER}" ] || DB_USER="$(env_value QUARKUS_DATASOURCE_USERNAME < "${WORK_DIR}/env")"
[ -n "${DB_USER}" ] || DB_USER="finanzminister"
DB_PASSWORD="$(env_value DB_PASSWORD < "${WORK_DIR}/env")"
[ -n "${DB_PASSWORD}" ] || DB_PASSWORD="$(env_value QUARKUS_DATASOURCE_PASSWORD < "${WORK_DIR}/env")"

case "${OLD_IMAGE_REF}" in
  *-mysql) DB_KIND="mysql" ;;
  *) case "${DB_URL}" in jdbc:mysql:*) DB_KIND="mysql" ;; *) DB_KIND="postgresql" ;; esac ;;
esac
if [ -z "${DB_URL}" ]; then
  if [ "${DB_KIND}" = "mysql" ]; then DB_URL="jdbc:mysql://localhost:3306/finanzminister"; else DB_URL="jdbc:postgresql://localhost:5432/finanzminister"; fi
fi
# jdbc:postgresql://host:5432/name?params -> host and name
db_address="${DB_URL#*://}"
DB_HOST="${db_address%%/*}"
DB_HOST="${DB_HOST%%:*}"
DB_NAME="${db_address#*/}"
DB_NAME="${DB_NAME%%\?*}"

# New image: same repository, new tag; MySQL images carry the "-mysql" suffix.
if [ -z "${IMAGE_REPO}" ]; then
  case "${OLD_IMAGE_REF}" in
    sha256:*) IMAGE_REPO="${DEFAULT_IMAGE_REPO}" ;;
    *@*) IMAGE_REPO="${OLD_IMAGE_REF%%@*}" ;;
    *)
      last_part="${OLD_IMAGE_REF##*/}"
      case "${last_part}" in
        *:*) IMAGE_REPO="${OLD_IMAGE_REF%:*}" ;;
        *) IMAGE_REPO="${OLD_IMAGE_REF}" ;;
      esac
      ;;
  esac
fi
if [ "${DB_KIND}" = "mysql" ]; then
  case "${TAG}" in *-mysql) ;; *) TAG="${TAG}-mysql" ;; esac
fi
NEW_IMAGE="${IMAGE_REPO}:${TAG}"

# Database container: explicit, the DB_URL host if it is a container, or the only running database.
if [ -z "${DB_CONTAINER}" ] && ! ${SKIP_BACKUP}; then
  if container_exists "${DB_HOST}"; then
    DB_CONTAINER="${DB_HOST}"
  else
    if [ "${DB_KIND}" = "mysql" ]; then db_image_pattern='mysql|mariadb'; else db_image_pattern='postgres'; fi
    candidates="$(docker ps --format '{{.Names}}|{{.Image}}' \
      | awk -F'|' -v pattern="(^|/)(${db_image_pattern})[^/]*$" '$2 ~ pattern { print $1 }')"
    [ -n "${candidates}" ] || die "No running ${DB_KIND} container found, pass it with --db NAME (or use --skip-backup)"
    [ "$(printf '%s\n' "${candidates}" | wc -l | tr -d ' ')" -eq 1 ] \
      || die "Several database containers found ($(printf "%s " ${candidates})), pass one with --db NAME"
    DB_CONTAINER="${candidates}"
  fi
fi

# Build the docker run arguments from the old container.
RUN_ARGS=(--detach --name "${APP_CONTAINER}")

while IFS= read -r line; do
  [ -n "${line}" ] && RUN_ARGS+=(--env "${line}")
done < "${WORK_DIR}/run-env"

NETWORK_MODE="$(inspect '{{.HostConfig.NetworkMode}}')"
case "${NETWORK_MODE}" in
  default | bridge) ;;
  *) RUN_ARGS+=(--network "${NETWORK_MODE}") ;;
esac
EXTRA_NETWORKS=()
while IFS= read -r network; do
  case "${network}" in
    '' | "${NETWORK_MODE}") ;;
    bridge) [ "${NETWORK_MODE}" = "default" ] || EXTRA_NETWORKS+=("${network}") ;;
    *) EXTRA_NETWORKS+=("${network}") ;;
  esac
done < <(inspect '{{range $name, $settings := .NetworkSettings.Networks}}{{println $name}}{{end}}')

HEALTH_URL=""
while IFS='|' read -r host_ip host_port container_port; do
  [ -n "${container_port}" ] || continue
  if [ -z "${host_port}" ]; then
    RUN_ARGS+=(--publish "${container_port}")
    continue
  fi
  case "${host_ip}" in
    '') binding="${host_port}:${container_port}" ;;
    *:*) binding="[${host_ip}]:${host_port}:${container_port}" ;;
    *) binding="${host_ip}:${host_port}:${container_port}" ;;
  esac
  RUN_ARGS+=(--publish "${binding}")
  if [ "${container_port}" = "8080/tcp" ] && [ -z "${HEALTH_URL}" ]; then
    case "${host_ip}" in
      '' | 0.0.0.0 | ::) HEALTH_URL="http://localhost:${host_port}/q/health/ready" ;;
      *:*) HEALTH_URL="http://[${host_ip}]:${host_port}/q/health/ready" ;;
      *) HEALTH_URL="http://${host_ip}:${host_port}/q/health/ready" ;;
    esac
  fi
done < <(inspect '{{range $port, $bindings := .HostConfig.PortBindings}}{{range $bindings}}{{.HostIp}}|{{.HostPort}}|{{$port}}{{println}}{{end}}{{end}}')
[ "$(inspect '{{.HostConfig.PublishAllPorts}}')" = "true" ] && RUN_ARGS+=(--publish-all)

while IFS='|' read -r type name source destination rw; do
  case "${type}" in
    volume) mount_source="${name}" ;;
    bind) mount_source="${source}" ;;
    *) continue ;;
  esac
  if [ "${rw}" = "true" ]; then
    RUN_ARGS+=(--volume "${mount_source}:${destination}")
  else
    RUN_ARGS+=(--volume "${mount_source}:${destination}:ro")
  fi
done < <(inspect '{{range .Mounts}}{{.Type}}|{{.Name}}|{{.Source}}|{{.Destination}}|{{.RW}}{{println}}{{end}}')

while IFS= read -r extra_host; do
  [ -n "${extra_host}" ] && RUN_ARGS+=(--add-host "${extra_host}")
done < <(inspect '{{range .HostConfig.ExtraHosts}}{{println .}}{{end}}')

RESTART_POLICY="$(inspect '{{.HostConfig.RestartPolicy.Name}}')"
RESTART_RETRIES="$(inspect '{{.HostConfig.RestartPolicy.MaximumRetryCount}}')"
case "${RESTART_POLICY}" in
  '' | no) ;;
  on-failure) [ "${RESTART_RETRIES}" -gt 0 ] && RUN_ARGS+=(--restart "on-failure:${RESTART_RETRIES}") || RUN_ARGS+=(--restart on-failure) ;;
  *) RUN_ARGS+=(--restart "${RESTART_POLICY}") ;;
esac

MEMORY="$(inspect '{{.HostConfig.Memory}}')"
[ "${MEMORY}" -gt 0 ] 2> /dev/null && RUN_ARGS+=(--memory "${MEMORY}")

# --- 2. Pull the new image --------------------------------------------------------------

log "Pulling ${NEW_IMAGE}"
docker pull "${NEW_IMAGE}" > /dev/null || die "Could not pull ${NEW_IMAGE}"
NEW_IMAGE_ID="$(docker image inspect --format '{{.Id}}' "${NEW_IMAGE}")"
if [ "${NEW_IMAGE_ID}" = "${OLD_IMAGE_ID}" ] && ! ${FORCE}; then
  log "${APP_CONTAINER} already runs ${NEW_IMAGE} (${NEW_IMAGE_ID:7:12}), nothing to do. Use --force to recreate it anyway."
  exit 0
fi
NEW_VERSION="$(docker image inspect --format '{{index .Config.Labels "org.opencontainers.image.version"}}' "${NEW_IMAGE}" 2> /dev/null || true)"
OLD_VERSION="$(docker image inspect --format '{{index .Config.Labels "org.opencontainers.image.version"}}' "${OLD_IMAGE_ID}" 2> /dev/null || true)"

cat <<EOF

  App container:  ${APP_CONTAINER}
  Old image:      ${OLD_IMAGE_REF} (${OLD_VERSION:-unknown version}, ${OLD_IMAGE_ID:7:12})
  New image:      ${NEW_IMAGE} (${NEW_VERSION:-unknown version}, ${NEW_IMAGE_ID:7:12})
  Database:       ${DB_KIND} "${DB_NAME}" as ${DB_USER} in container ${DB_CONTAINER:-(no backup)}
  Backup to:      $(if ${SKIP_BACKUP}; then echo "(skipped)"; else echo "${BACKUP_DIR}"; fi)
  Health check:   ${HEALTH_URL:-(none, port 8080 is not published; checking the logs only)}

  New container:  docker run $(printf '%q ' "${RUN_ARGS[@]}" | sed -E 's/(PASSWORD=)([^ \\]|\\.)*/\1***/g')${NEW_IMAGE}
EOF
[ ${#EXTRA_NETWORKS[@]} -eq 0 ] || echo "  Then connect:   ${EXTRA_NETWORKS[*]}"
echo

if ! ${ASSUME_YES}; then
  printf 'Continue? [y/N] '
  read -r answer || answer=""
  case "${answer}" in [yY] | [yY][eE][sS]) ;; *) die "Aborted" ;; esac
fi

# --- 3. Stop the app and back up the database -------------------------------------------

PHASE="stopping"
log "Stopping ${APP_CONTAINER}"
docker stop "${APP_CONTAINER}" > /dev/null
docker rename "${APP_CONTAINER}" "${OLD_CONTAINER}"

if ! ${SKIP_BACKUP}; then
  mkdir -p "${BACKUP_DIR}"
  BACKUP_FILE="${BACKUP_DIR}/finanzminister-${DB_KIND}-$(date +%Y%m%d-%H%M%S).sql"
  log "Backing up database ${DB_NAME} from ${DB_CONTAINER} to ${BACKUP_FILE}"
  (umask 077 && backup_database > "${BACKUP_FILE}") || {
    rm -f "${BACKUP_FILE}"
    BACKUP_FILE=""
    die "Backup failed"
  }
  [ -s "${BACKUP_FILE}" ] || {
    rm -f "${BACKUP_FILE}"
    BACKUP_FILE=""
    die "Backup is empty"
  }
  SCHEMA_BEFORE="$(schema_state)"
fi

# --- 4. Start the new container ---------------------------------------------------------

log "Starting ${APP_CONTAINER} with ${NEW_IMAGE}"
PHASE="started"
docker run "${RUN_ARGS[@]}" "${NEW_IMAGE}" > /dev/null
for network in ${EXTRA_NETWORKS[@]+"${EXTRA_NETWORKS[@]}"}; do
  docker network connect "${network}" "${APP_CONTAINER}"
done

# --- 5. Wait for startup and Flyway migration ------------------------------------------

log "Waiting up to ${TIMEOUT}s for the app to start (Flyway migrates the database now)"
deadline=$(($(date +%s) + TIMEOUT))
started=false
while [ "$(date +%s)" -lt "${deadline}" ]; do
  status="$(docker container inspect --format '{{.State.Status}}|{{.RestartCount}}' "${APP_CONTAINER}")"
  case "${status}" in
    exited* | dead*) die "The new container stopped" ;;
    *\|0) ;;
    *) die "The new container crashed and was restarted" ;;
  esac
  if ! ${started}; then
    app_logs="$(docker logs "${APP_CONTAINER}" 2>&1)"
    case "${app_logs}" in
      *"started in"*)
        started=true
        printf '%s\n' "${app_logs}" | grep -iE 'flyway|migrat|started in' | sed 's/^/    /' || true
        ;;
    esac
  fi
  if ${started}; then
    if [ -z "${HEALTH_URL}" ] || ! command -v curl > /dev/null 2>&1; then
      break
    fi
    if curl -fsS -o /dev/null --max-time 5 "${HEALTH_URL}" 2> /dev/null; then
      log "Health check OK: ${HEALTH_URL}"
      break
    fi
  fi
  sleep 2
done
[ "$(date +%s)" -lt "${deadline}" ] || die "The app did not become ready within ${TIMEOUT}s"

# --- 6. Clean up ------------------------------------------------------------------------

PHASE="done"
if ${KEEP_OLD}; then
  log "Old container kept as ${OLD_CONTAINER} (stopped)"
else
  docker rm "${OLD_CONTAINER}" > /dev/null
fi

log "Upgrade finished: ${APP_CONTAINER} runs ${NEW_IMAGE}${NEW_VERSION:+ (${NEW_VERSION})}"
[ -z "${BACKUP_FILE}" ] || echo "    Backup: ${BACKUP_FILE}"
echo "    Logs:   docker logs -f ${APP_CONTAINER}"
echo "    The old image ${OLD_IMAGE_ID:7:12} stays on disk for a manual rollback; remove unused images with: docker image prune"
