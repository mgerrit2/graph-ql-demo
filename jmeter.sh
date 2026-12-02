cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
rm -rf load-test/run1 load-test/results-run1.jtl
jmeter -q "load-test/jmeter.properties" -n -t "load-test/Thread Group graphQL demo.jmx" -l "load-test/results-run1.jtl" -e -o "load-test/run1"