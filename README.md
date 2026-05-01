# Gauge Example: runner_connection_timeout not picked from project config

## Prerequisites

- [Gauge](https://docs.gauge.org/getting_started/installing-gauge) installed
- Java 11+ installed
- Gauge Java plugin installed: gauge install java

## How to Run

    git clone <this-repo>
    cd gauge-hello-world

### Test 1: Set runner_connection_timeout=1 in project config (default.properties)

This is already configured in env/default/default.properties.

    gauge run specs/timeout_bug_demo.spec --log-level=debug

Expected result: **PASSES** (value is ignored).

#### Expected output

    gauge-java took 334milliseconds to load and scan. This should be less than 'runner_connection_timeout' config value.
    run 'gauge config runner_connection_timeout' and verify that it is < 334
    Successfully made the connection with runner with port: 55425
    === TIMEOUT ENV VARS (as seen by Java runner) ===
    runner_connection_timeout = 1
    =================================================
    Specifications: 1 executed  1 passed  0 failed  0 skipped

Key observations:
- gauge-java itself logs it took 334ms to start
- runner_connection_timeout is set to 1ms (visible as env var in the Java runner)
- Gauge still connected successfully
- The 1ms value from default.properties was ignored

### Test 2: Set runner_connection_timeout=1 via gauge config (global config)

    gauge config runner_connection_timeout 1
    gauge run specs/timeout_bug_demo.spec --log-level=debug

Expected result: **FAILS** with "Timed out connecting to java" (value is picked up).

#### Expected output

    Failed to start gauge API: Timed out connecting to java

**Remember to restore the default after this test:**

    gauge config runner_connection_timeout 30000

## Summary

Same value (runner_connection_timeout=1), same project, different result depending
on where it is configured:

| Source                          | Value | Result                          |
|---------------------------------|-------|---------------------------------|
| env/default/default.properties  | 1     | PASSES (value ignored)          |
| gauge config (global)           | 1     | FAILS with connection timeout   |

## Root Cause

In config/configuration.go of the Gauge source code (https://github.com/getgauge/gauge):

RunnerConnectionTimeout does NOT check os.Getenv (ignores project properties):

    func RunnerConnectionTimeout() time.Duration {
        intervalString := getFromConfig(runnerConnectionTimeout)
        return convertToTime(intervalString, defaultRunnerConnectionTimeout, runnerConnectionTimeout)
    }

For comparison, RunnerRequestTimeout DOES check os.Getenv first:

    func RunnerRequestTimeout() time.Duration {
        intervalString := os.Getenv(runnerRequestTimeout)
        if intervalString == "" {
            intervalString = getFromConfig(runnerRequestTimeout)
        }
        return convertToTime(intervalString, defaultRunnerRequestTimeout, runnerRequestTimeout)
    }

Gauge env/env.go loads all properties from env/default/*.properties and calls
os.Setenv() for each key-value pair. So runner_connection_timeout=1 IS set as an
OS environment variable (the Java runner can see it), but RunnerConnectionTimeout()
in the Go core never calls os.Getenv() to read it.

## Workaround

The only way to set runner_connection_timeout is globally (per machine):

    gauge config runner_connection_timeout 90000

This writes to ~/.gauge/config/gauge.properties (machine-level, not project-level).

## Environment

- Gauge: 1.6.8
- Java Plugin: 0.11.2
- OS: macOS
