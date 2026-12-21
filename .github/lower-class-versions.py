"""Lower class-file headers that this build's JDK cannot read.

Some of the YouTube engine's jars are published from a JDK 25 build, so every
class inside them says major version 69, and this build's JDK 17 refuses to
read them. Their source targets an older Java; only the header says otherwise.
Lowering the header to 61 (Java 17) in the resolved jars in the Gradle cache is
what lets the same source compile and run here.

Run after the dependencies are downloaded and before anything compiles.
"""

import glob
import os
import shutil
import tempfile
import zipfile

ROOTS = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1')
READABLE = 61


def lower(jar):
    changed = 0
    handle, temp = tempfile.mkstemp(suffix='.jar')
    os.close(handle)
    try:
        with zipfile.ZipFile(jar) as source, zipfile.ZipFile(temp, 'w') as target:
            for item in source.infolist():
                data = source.read(item.filename)
                if item.filename.endswith('.class') and len(data) > 8:
                    if data[6] == 0 and data[7] > READABLE:
                        data = bytes(data[:7]) + bytes([READABLE]) + data[8:]
                        changed += 1
                target.writestr(item, data)
        if changed:
            shutil.move(temp, jar)
        else:
            os.unlink(temp)
    except Exception:
        if os.path.exists(temp):
            os.unlink(temp)
        raise
    return changed


def main():
    touched = 0
    for jar in glob.glob(ROOTS + '/**/*.jar', recursive=True):
        if 'sources' in jar or 'javadoc' in jar:
            continue
        try:
            changed = lower(jar)
        except Exception as error:
            print('skipped', os.path.basename(jar), error)
            continue
        if changed:
            touched += 1
            print('lowered', changed, 'classes in', os.path.basename(jar))
    print('jars lowered:', touched)


if __name__ == '__main__':
    main()
