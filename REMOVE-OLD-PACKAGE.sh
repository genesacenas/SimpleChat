#!/bin/sh
# Run inside the SimpleChat clone AFTER unzipping this fix.
# Removes the old com.example sources so build.sh does not compile duplicates.
rm -rf app/src/com/example
echo "Old package removed. Remaining sources:"
find app/src -name '*.java'
