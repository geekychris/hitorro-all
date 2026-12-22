#!/usr/bin/env bash
# Nightly family build (HITORRO-112): clone every module the root pom lists and
# `mvn install` them together, so a library change that breaks a consumer shows up.
#   scripts/family-build.sh                  clone what is missing, build, summarise
#   scripts/family-build.sh --list-modules   print the module list and exit
set -euo pipefail
cd "$(dirname "$0")/.."
base=${HITORRO_GIT_BASE:-https://github.com/geekychris}

# The root pom is the one list of modules; hitorro-app lives in this repository.
modules=$(sed -n 's/^[[:space:]]*<module>\([^<]*\)<\/module>.*/\1/p' pom.xml | grep -vx 'hitorro-app')
[ -n "$modules" ] || { echo 'family-build: no modules found in pom.xml' >&2; exit 1; }
if [ "${1:-}" = --list-modules ]; then printf '%s\n' "$modules"; exit 0; fi

for m in $modules; do
  # An existing checkout is built as it is, never pulled, stashed or switched.
  [ -f "$m/pom.xml" ] && continue
  # Private modules are declared under siblings: in cloudstack.build.yaml, so
  # Jenkins clones them (with its credential) to ../hitorro-all-<name> first.
  sibling="../hitorro-all-${m#hitorro-}"
  if [ -f "$sibling/pom.xml" ]; then
    echo "family-build: copying $m from $sibling"
    rm -rf "$m"
    cp -a "$sibling" "$m"
  else
    echo "family-build: cloning $m"
    # No branch named: several repositories use master, not main.
    GIT_TERMINAL_PROMPT=0 git clone -q --depth 1 "$base/$m.git" "$m"
  fi
  [ -f "$m/pom.xml" ] || { echo "family-build: $m has no pom.xml" >&2; exit 1; }
done
for m in $modules; do
  if [ -d "$m/.git" ]; then echo "family-build: $m $(git -C "$m" rev-parse --short HEAD)"; fi
done

# Never ~/.m2 (nor Jenkins' shared cache): this installs versions already published.
repo="$PWD/.mvn-repo/family"
rm -rf "$repo"
find . -type d -name surefire-reports -path '*/target/*' -prune -exec rm -rf {} +
rc=0
mvn -B -ntp -fae -s .mvn/ci-settings.xml -Dmaven.repo.local="$repo" install || rc=$?

reports=$(find . -path '*/target/surefire-reports/TEST-*.xml')
[ -n "$reports" ] || { echo 'family-build: no test reports: no tests ran' >&2; exit 1; }
echo "== family-build: test totals"
printf '%s\n' "$reports" | xargs awk '
  /<testsuite / && !(FILENAME in seen) { seen[FILENAME]=1
    for (i=1;i<=split("tests failures errors skipped",k," ");i++)
      if (match($0, " " k[i] "=\"[0-9]+\"")) { v=substr($0,RSTART,RLENGTH); gsub(/[^0-9]/,"",v); n[k[i]]+=v } }
  END { printf "run=%d failures=%d errors=%d skipped=%d\n", n["tests"], n["failures"], n["errors"], n["skipped"] }'
echo "== family-build: skip reasons"
printf '%s\n' "$reports" | xargs awk '/<skipped/ { if (match($0,/message="[^"]*"/)) print substr($0,RSTART+9,RLENGTH-10); else print "(no reason given)" }' | sort | uniq -c | sort -rn

# Consumers pinned to a version other than the sibling's source are NOT tested
# against that source: list what came from hitorro-maven instead of this build.
echo "== family-build: com.hitorro versions taken from hitorro-maven, not built here"
for f in "$repo"/com/hitorro/*/*/_remote.repositories; do
  [ -f "$f" ] || continue
  grep -q '>hitorro-maven=' "$f" && ! grep -q '>=' "$f" || continue
  d=${f%/_remote.repositories}; a=${d%/*}
  echo "${a##*/}:${d##*/}"
done
exit "$rc"
