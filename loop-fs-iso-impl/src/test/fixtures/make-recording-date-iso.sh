#!/bin/sh
# Generate a plain ISO 9660 image with two file recording dates around 2028.
set -eu
export TZ=UTC LC_ALL=C
output=${1:-iso9660-2028-boundary.iso}
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
printf 'Before the cutoff\n' > "$scratch/BEFORE.TXT"
printf 'After the cutoff\n' > "$scratch/AFTER.TXT"
touch -t 202712312359.59 "$scratch/BEFORE.TXT"
touch -t 202801010000.00 "$scratch/AFTER.TXT"
"${ISO_WRITER:-genisoimage}" -quiet -iso-level 1 -V DATE_BOUNDARY -o "$output" "$scratch"

# Some genisoimage versions write an out-of-range UTC offset for the 2028
# entry. The input dates are UTC. Check their six date bytes and set both
# recording offsets explicitly to zero so the fixture isolates the year field.
python3 - "$output" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
image = bytearray(path.read_bytes())
pvd = 16 * 2048
assert image[pvd:pvd + 7] == b"\x01CD001\x01", "Expected an ISO 9660 primary volume descriptor"
offset = int.from_bytes(image[pvd + 158:pvd + 162], "little") * 2048
expected = {
    b"BEFORE.TXT;1": bytes((127, 12, 31, 23, 59, 59)),
    b"AFTER.TXT;1": bytes((128, 1, 1, 0, 0, 0)),
}
while image[offset] and expected:
    length = image[offset]
    name_length = image[offset + 32]
    name = bytes(image[offset + 33:offset + 33 + name_length])
    if name in expected:
        assert image[offset + 18:offset + 24] == expected.pop(name), name
        image[offset + 24] = 0
    offset += length
assert not expected, f"Missing file records: {expected}"
path.write_bytes(image)
PY
