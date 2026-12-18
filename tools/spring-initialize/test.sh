#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cd "$tmp"

for layout in single multi; do
    dir="$layout project"
    "$root/springkit" initialize "$layout" hello-app io.example "$dir"
    app=$dir
    if [[ $layout == multi ]]; then app="$dir/hello-app-presentation"; fi
    src="$app/src/main/kotlin/io/example/helloapp/Application.kt"
    grep -Fxq 'package io.example.helloapp' "$src"
    grep -Fq 'class HelloAppApplication' "$src"
    test -x "$dir/gradlew"
    cmp "$root/shared/gradle/gradle/wrapper/gradle-wrapper.jar" "$dir/gradle/wrapper/gradle-wrapper.jar"
    if grep -rIE '__SPRINGKIT_|declarative-rest-docs' "$dir"; then exit 1; fi
    if "$root/springkit" initialize single other io.example "$dir" 2>/dev/null; then exit 1; fi
    grep -Fxq 'rootProject.name = "hello-app"' "$dir/settings.gradle.kts"
done
if "$root/springkit" initialize other app io.example 2>/dev/null; then exit 1; fi
if "$root/springkit" initialize single ../app io.example 2>/dev/null; then exit 1; fi
if "$root/springkit" initialize multi app io.class 2>/dev/null; then exit 1; fi
