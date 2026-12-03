#!/usr/bin/env bash
set -euo pipefail

# to let this work,change the user defined variable "target_host" to "graph-ql-demo" in the file "Thread Group graphQL demo.jmx"

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

# force remove previous run artifacts
sudo rm -rf load-test/run1 load-test/results-run1.jtl

docker compose --profile loadtest up --abort-on-container-exit jmeter