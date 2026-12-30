#!/usr/bin/env python3
"""Deep pre-push check for cangxia. Run: python3 tools/deep_check.py
Covers: duplicate imports, fully-qualified extension calls (compile risk),
source-string test assertions vs current code, strings 6 locales,
version consistency, dialog CleanDialogWindow coverage, overlay touch/opaque.
Exit 1 on any failure. No network, no Gradle."""
import collections, glob, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
fails = []
def check(name, ok, detail=""):
    print(("PASS " if ok else "FAIL ") + name + ((" :: " + detail) if detail and not ok else ""))
    if not ok: fails.append(name + " " + detail)

kt = glob.glob('app/src/**/*.kt', recursive=True)
main_kt = glob.glob('app/src/main/**/*.kt', recursive=True)

# 1 duplicate imports + fully-qualified extension-call risk (.androidx. / .kotlinx.)
dup, fq = [], []
for f in kt:
    lines = open(f, encoding='utf-8', errors='ignore').read().splitlines()
    imps = [l.strip() for l in lines if l.startswith('import ')]
    dup += [f + ' ' + k for k, v in collections.Counter(imps).items() if v > 1]
    for i, l in enumerate(lines, 1):
        if re.search(r'\.(androidx|kotlinx)\.', l) and not l.startswith('import'):
            fq.append(f"{f}:{i} {l.strip()[:100]}")
check('no duplicate imports', not dup, '; '.join(dup[:5]))
check('no fully-qualified extension calls', not fq, '; '.join(fq[:5]))

# 2 source-string assertions: val x = File("src/main/...").readText(); assertTrue/False(x.contains("lit"))
bad, checked = [], 0
for tf in glob.glob('app/src/test/**/*.kt', recursive=True):
    s = open(tf, encoding='utf-8', errors='ignore').read()
    varmap = {m.group(1): m.group(2) for m in re.finditer(r'val (\w+) = (?:java\.io\.)?File\("([^"]+)"\)\.readText\(\)', s)}
    for var, path in varmap.items():
        if '$' in path: continue
        full = 'app/' + path if path.startswith('src/') else path
        if not os.path.exists(full):
            bad.append(f"{tf} missing {path}"); continue
        content = open(full, encoding='utf-8', errors='ignore').read()
        for m in re.finditer(r'assert(True|False)\((?:[^()]|\([^()]*\))*?' + re.escape(var) + r'\.contains\("((?:[^"\\]|\\.)*)"\)', s):
            lit = m.group(2).replace('\\"', '"').replace('\\\\', '\\').replace('\\n', '\n')
            if '$' in lit: continue
            checked += 1
            present = lit in content
            # assertTrue(!x.contains) handled: '!' before var
            neg = bool(re.search(r'!\s*' + re.escape(var) + r'\.contains\("' + re.escape(m.group(2)) + r'"\)', s))
            want = (m.group(1) == 'True') != neg
            if present != want:
                bad.append(f"{tf}:{s[:m.start()].count(chr(10))+1} {path} want={want} lit={lit[:80]}")
check(f'source-string assertions ({checked})', not bad, '; '.join(bad[:8]))

# 3 strings: 6 locales equal counts, no dup keys, no raw apostrophes, valid-ish XML
counts = {}
for f in sorted(glob.glob('app/src/main/res/values*/strings.xml')):
    s = open(f, encoding='utf-8').read()
    keys = re.findall(r'<string name="([^"]+)"', s)
    counts[f] = len(keys)
    dups = [k for k, v in collections.Counter(keys).items() if v > 1]
    raw = [l for l in s.splitlines() if '<string' in l and "'" in l and "\\'" not in l]
    check(f'strings {f}', not dups and not raw, f'dup={dups} raw={raw[:2]}')
check('strings counts equal', len(set(counts.values())) == 1, str(counts))

# 4 version consistency build.gradle.kts / README badge / CHANGELOG head
gradle = open('app/build.gradle.kts').read()
vn = re.search(r'versionName = "([^"]+)"', gradle).group(1)
vc = re.search(r'versionCode = (\d+)', gradle).group(1)
readme = open('README.md').read(); changelog = open('CHANGELOG.md').read()
check('version consistency', f'Version-{vn}-blue' in readme and f'## {vn} ' in changelog,
      f'gradle={vn}/{vc}')

# 5 dialog coverage: every AlertDialog/Dialog file calls CleanDialogWindow()
missing = [f for f in main_kt
           if ('AlertDialog(' in open(f, encoding='utf-8', errors='ignore').read()
               or re.search(r'(?<!\w)Dialog\(', open(f, encoding='utf-8', errors='ignore').read()))
           and 'CleanDialogWindow()' not in open(f, encoding='utf-8', errors='ignore').read()]
check('dialog CleanDialogWindow coverage', not missing, '; '.join(missing))

# 6 overlay touch/opaque + bubble size + drawer opaque
dlg = open('app/src/main/java/com/zilo1002/cangxia/ui/home/UserThemeDialog.kt').read()
check('overlay consumes touch', '.pointerInput(Unit)' in dlg and 'it.consume()' in dlg)
check('overlay opaque surface', 'surface.copy(alpha = 1f)' in dlg)
check('overlay import pointerInput', 'import androidx.compose.ui.input.pointer.pointerInput' in dlg)
drawer = open('app/src/main/java/com/zilo1002/cangxia/ui/home/HomeDrawer.kt').read()
check('drawer opaque container', 'drawerContainerColor = opaqueOver(' in drawer)
topbar = open('app/src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt').read()
check('bubble 32dp', 'Modifier.size(32.dp)' in topbar)

print(f"\n{'ALL PASS' if not fails else str(len(fails)) + ' FAILURES'} (version {vn}/{vc})")
sys.exit(1 if fails else 0)

# exit-transition: predictive back off, preview first frame
assert 'enableOnBackInvokedCallback="false"' in open("app/src/main/AndroidManifest.xml").read()
assert "mutableIntStateOf(1)" in open("app/src/main/java/com/zilo1002/cangxia/ui/splash/Splash.kt").read()
print("PASS exit instant swap / preview stable")
