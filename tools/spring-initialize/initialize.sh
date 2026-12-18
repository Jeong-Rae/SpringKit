#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C

usage() {
    echo '사용법: ./springkit initialize <single|multi> <artifact> <group> [출력 경로]' >&2
    exit 2
}

(( $# == 3 || $# == 4 )) || usage
case "$1" in
    single) layout=spring-boot-kotlin ;;
    multi) layout=spring-boot-kotlin-multi-module ;;
    *) usage ;;
esac

artifact=$2
group=$3
output=${4-$artifact}
[[ $artifact =~ ^[a-z][a-z0-9]*(-[a-z0-9]+)*$ ]] || usage
[[ $group =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$ ]] || usage
package=$group.${artifact//-/}
IFS=. read -ra parts <<< "$package"
for part in "${parts[@]}"; do
    case "$part" in
        as|break|class|continue|do|else|false|for|fun|if|in|interface|is|null|object|package|return|super|this|throw|true|try|typealias|typeof|val|var|when|while)
            echo "Kotlin 예약어를 패키지 이름으로 사용할 수 없습니다. $part" >&2
            exit 2 ;;
    esac
done
IFS=- read -ra words <<< "$artifact"
class=
for word in "${words[@]}"; do class+=${word^}; done

root=$(cd "$(dirname "$0")" && pwd)
shared=$root/../../shared/gradle
template=$root/templates/$layout
mkdir -- "$output"
cp -R "$shared"/{.editorconfig,.gitattributes,gradle,gradle.properties,gradlew,gradlew.bat} "$output/"

shopt -s globstar dotglob
for source in "$template"/**/*; do
    [[ -f $source ]] || continue
    path=${source#"$template/"}
    path=${path//__SPRINGKIT_ARTIFACT__/$artifact}
    path=${path//__SPRINGKIT_PACKAGE_PATH__/${package//.//}}
    target=$output/$path
    mkdir -p -- "${target%/*}"
    sed -e "s/__SPRINGKIT_ARTIFACT__/$artifact/g" \
        -e "s/__SPRINGKIT_PROJECT_NAME__/$artifact/g" \
        -e "s/__SPRINGKIT_GROUP__/$group/g" \
        -e "s/__SPRINGKIT_PACKAGE_NAME__/$package/g" \
        -e "s/__SPRINGKIT_APPLICATION_CLASS__/${class}Application/g" \
        "$source" > "$target"
done
printf '%s\n' "$output"
