"""Print the centre of the first node whose text or content-desc matches, from a uiautomator dump."""
import re, sys, xml.etree.ElementTree as ET

tree = ET.parse(sys.argv[1])
needle = sys.argv[2]
for node in tree.iter():
    text = node.get('text') or ''
    desc = node.get('content-desc') or ''
    if needle in text or needle in desc:
        bounds = re.findall(r'\d+', node.get('bounds', ''))
        if len(bounds) == 4:
            x1, y1, x2, y2 = map(int, bounds)
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
print('not found: ' + needle, file=sys.stderr)
sys.exit(1)
