#!/bin/sh
# Quick lookups in the extracted 26.3 sources: api_lookup.sh <file-glob-under-src> <grep-regex>
S=/c/Users/VivianV/AppData/Local/Temp/claude/eeca446b766820bb/306ef746-efc2-438c-aa14-7d98a7e0d956/scratchpad/src263
cd "$S" || exit 1
grep -n -E "$2" $1 2>/dev/null | head -${3:-8}
