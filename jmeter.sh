#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

# to let this work,change the user defined variable "target_host" to "localhost" in the file "Thread Group graphQL demo.jmx"

# remove previous run artifacts
sudo rm -rf load-test/run1 load-test/results-run1.jtl

# run JMeter in non-GUI mode and generate HTML report
jmeter -q "load-test/jmeter.properties" -n -t "load-test/Thread Group graphQL demo.jmx" -l "load-test/results-run1.jtl" -e -o "load-test/run1"