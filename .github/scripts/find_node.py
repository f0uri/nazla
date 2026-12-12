"""Print the centre of the node that carries this content-desc (preferred) or text."""
import re, sys, xml.etree.ElementTree as ET

tree = ET.parse(sys.argv[1])
needle = sys.argv[2]
by_desc = []
by_text = []
for node in tree.iter():
    bounds = re.findall(r'\d+', node.get('bounds', ''))
    if len(bounds) != 4:
        continue
    centre = ((int(bounds[0]) + int(bounds[2])) // 2, (int(bounds[1]) + int(bounds[3])) // 2)
    if (node.get('content-desc') or '') == needle:
        by_desc.append(centre)
    elif needle in (node.get('text') or ''):
        by_text.append(centre)

for candidate in by_desc + by_text:
    print(*candidate)
    sys.exit(0)
print('not found: ' + needle, file=sys.stderr)
sys.exit(1)
