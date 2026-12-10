#!/usr/bin/env bash
set -euo pipefail

cd /home/mgerrit2/dev-ubuntu/software-projects-ubuntu/graph-ql-demo

# Load valid KEY=VALUE entries from .env while skipping comments, blanks,
# and keys with characters invalid in bash variable names (such as '.' or '-').
while IFS= read -r line || [[ -n "$line" ]]; do
  line="${line%$'\r'}"
  [[ -z "$line" || "$line" =~ ^[[:space:]]*# ]] && continue
  if [[ "$line" =~ ^([A-Za-z_][A-Za-z0-9_]*)=(.*)$ ]]; then
    export "${BASH_REMATCH[1]}=${BASH_REMATCH[2]}"
  fi
done < /home/mgerrit2/dev-ubuntu/software-projects-ubuntu/.env

chmod +x ./gradlew
./gradlew bootJar

exec java -Dspring.threads.virtual.enabled=true \
          -Dspring.profiles.active=prod \
          -jar build/libs/graph-ql-demo-0.0.1-SNAPSHOT.jar