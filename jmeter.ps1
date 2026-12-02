Set-Location -Path $PSScriptRoot
jmeter -q "load-test/jmeter.properties" -n -t "load-test/Thread Group graphQL demo.jmx" -l "load-test/results-run1.jtl" -e -o "load-test/run1"