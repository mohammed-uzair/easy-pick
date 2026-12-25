#!/usr/bin/env bash
# Fails when Kotlin code or tests read the system clock or zone. Only the app's time module may.
set -euo pipefail
cd "$(dirname "$0")/.."

pattern='Clock\.System|Clock\.system|System\.currentTimeMillis|Instant\.now\(|LocalDate(Time)?\.now\(|currentSystemDefault\(|\.currentTimeZone\('
# The Java ways. The leading boundary keeps names that only end in one of these from matching.
pattern+='|ZoneId\.systemDefault\(|Calendar\.getInstance\('
pattern+='|(^|[^A-Za-z0-9_])((ZonedDateTime|OffsetDateTime|LocalTime|YearMonth|Year|MonthDay)\.now\(|Date\(\))'

status=0
git grep -nE --untracked "$pattern" -- '*.kt' ':(exclude).revamp' \
  ':(exclude)core/common/src/main/kotlin/com/mohammeduzair/easypick/core/common/di/TimeModule.kt' || status=$?

# git grep: 0 is a match, 1 is none, anything else means the search itself failed.
case "$status" in
  0)
    echo "System time is read above. Inject Clock or TimeZone instead." >&2
    exit 1
    ;;
  1) echo "No code reads the system time." ;;
  *) exit "$status" ;;
esac
