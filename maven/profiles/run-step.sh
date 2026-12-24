#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
    echo "用法: ./run-step.sh <step 目录> [传给 mvn 的参数...]" >&2
    echo "示例: ./run-step.sh step-01-basic -Pprod" >&2
    exit 1
fi

root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
step_dir="$1"
shift

cd "$root_dir/$step_dir"
mvn -q clean compile "$@"
java -cp target/classes io.github.daihaowxg.mavenprofiles.ProfileDemoApp
