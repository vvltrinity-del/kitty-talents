#!/bin/sh
# errs.sh <FileName.java> : list unique compile errors for one file (line | message | symbol)
cd "$(dirname "$0")/../.."
awk -v f="$1" '$0 ~ f":[0-9]+: error" {line=$0; sub(/.*\.java:/,"",line); getline a; getline b; getline c; if (line ~ /cannot find symbol/) print line " | " c " | " a; else print line " | " a}' build/port.log | sed -E 's/ +/ /g' | sort -t: -k1,1n -u
