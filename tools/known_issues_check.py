#!/usr/bin/env python3
"""Deep KNOWN-ISSUES check for cangxia (written 2026-12-31, Jin's order).

Run before every push:  python3 tools/known_issues_check.py
Exit 1 on any FAIL. WARN = known limit that static checks cannot prove
fixed on device; WARNs are printed honestly, never hidden.

Covers every issue class hit on 2026-12-30/31:
 1 screen flash / ghost transitions (drawer, dialog, theme editor layering)
 2 dialog enter/exit fade (CleanDialogWindow coverage, per-dialog)
 3 overlay click-through (theme editor overlay must eat touches)
 4 semi-transparent surfaces (editor/drawer opaque)
 5 frame-skip entry paths (theme/splash/drawer entries: no all-at-once
   Column+verticalScroll, lazy lists, staged entry frames, state isolation)
 6 selection bubble size (32dp bubble / 18dp icon, one row, uniform)
 7 preview completeness (5 preview pages, 10 toolbar styles drawn,
   reader-menu preview 5+partial / full, selection preview in pager)
 8 stale source-string assertions vs current code
 9 missing imports / compile risks (duplicate imports, fully-qualified
   extension calls, used-but-not-imported pointerInput class of bug)
10 strings 6 locales, version consistency
11 Gitee keep-latest-5 note (release hygiene reminder, not code)
No network, no Gradle, no push.
"""
import collections, glob, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
fails, warns = [], []
def check(name, ok, detail=""):
    print(("PASS " if ok else "FAIL ") + name + ((" :: " + detail) if detail and not ok else ""))
    if not ok: fails.append(name)
def warn(name, detail):
    print("WARN " + name + " :: " + detail); warns.append(name)
def read(p):
    return open(p, encoding='utf-8', errors='ignore').read() if os.path.exists(p) else ""
kt = glob.glob('app/src/**/*.kt', recursive=True)
main_kt = glob.glob('app/src/main/**/*.kt', recursive=True)
HOME = 'app/src/main/java/com/zilo1002/cangxia/ui/home/'
dlg = read(HOME + 'UserThemeDialog.kt')
home = read(HOME + 'HomeScreen.kt')
drawer = read(HOME + 'HomeDrawer.kt')
topbar = read(HOME + 'HomeTopBar.kt')
dialogs = read(HOME + 'HomeDialogs.kt')
splash = read('app/src/main/java/com/zilo1002/cangxia/ui/splash/Splash.kt')
chrome = read('app/src/main/java/com/zilo1002/cangxia/ui/theme/ScenePopupChrome.kt')
main_act = read('app/src/main/java/com/zilo1002/cangxia/MainActivity.kt')

print("== 1 screen flash / ghost transitions ==")
# Editor overlay composed AFTER drawer/home content (was before -> hidden/ghost)
check('theme overlay host after drawer content',
      home.rfind('UserThemeOverlayHost(') > home.find('ModalNavigationDrawer') > 0)
check('theme overlay zIndex(30f)', 'zIndex(30f)' in dlg)
# Dialog closed + two frames before editor opens (no same-frame stacking)
check('custom theme direct same-frame entry, no home frame (both entries)',
      home.count('userThemeOpenState.value = true; settingsOpen = false') == 2
      and 'withFrameNanos {}; androidx.compose.runtime.withFrameNanos {}; userThemeOpenState' not in home)
check('instant opaque drawer: no slide/drag, opaque scrim',
      'gesturesEnabled = false' in home and 'scrimColor = com.zilo1002.cangxia.ui.theme.CangxiaBackground.copy(alpha = 1f)' in home
      and 'drawerState.close()' not in home and 'drawerState.open()' not in home)
check('drawer dialogs are opaque overlays, no AlertDialog window',
      'OpaqueOverlayDialog(' in dialogs and 'AlertDialog(' not in dialogs and 'AlertDialog(' not in home)
check('splash settings direct opaque page, feature intact',
      'zIndex(20f).background(CangxiaBackground.copy(alpha = 1f))' in splash
      and 'Dialog(onDismissRequest = onDismiss' not in splash and 'SplashOverlay(cfg)' in splash)
# Drawer targets open only after drawer closes
drawer_targets = ['onAppearance', 'onSecurity', 'onTags', 'onBackup', 'onSplash', 'onMedia']
check('drawer entries snap drawer shut first',
      all(re.search(rf'{t} = \{{ scope\.launch \{{ drawerState\.snapTo', home) for t in drawer_targets),
      str([t for t in drawer_targets if not re.search(rf'{t} = \{{ scope\.launch \{{ drawerState\.snapTo', home)]))
check('NavHost transitions None present', main_act.count('EnterTransition.None') >= 3
      and main_act.count('ExitTransition.None') >= 3)
check('theme editor first frame seeded with picture (peekPicture)',
      'UserTheme.peekPicture' in dlg and 'fun peekPicture(' in
      read('app/src/main/java/com/zilo1002/cangxia/ui/theme/UserTheme.kt'))

print("== 2 dialog fade ==")
check('CleanDialogWindow sets window animations 0',
      'fun CleanDialogWindow()' in chrome and 'setWindowAnimations(0)' in chrome)
missing, dialog_count = [], 0
for f in main_kt:
    s = read(f)
    n = s.count('AlertDialog(') + len(re.findall(r'(?<!\w)Dialog\(', s))
    if n:
        dialog_count += n
        if 'CleanDialogWindow()' not in s: missing.append(f)
check(f'every dialog file calls CleanDialogWindow ({dialog_count} dialogs)',
      not missing, '; '.join(missing))
# Honest limit: SideEffect runs after first composition; system may start
# window animation before it. Static check cannot prove zero first-frame fade.
if 'SideEffect' in chrome:
    warn('dialog first-frame fade',
         'CleanDialogWindow is a SideEffect (post-composition); platform may '
         'start window animation first frame on some devices. Full fix = '
         'convert dialogs to same-window overlays. Device-verify.')

print("== 3 overlay click-through ==")
check('overlay consumes all touches', '.pointerInput(Unit)' in dlg and 'it.consume()' in dlg)
check('overlay pointerInput imported',
      'import androidx.compose.ui.input.pointer.pointerInput' in dlg)

print("== 4 semi-transparent surfaces ==")
check('editor surface opaque', 'surface.copy(alpha = 1f)' in dlg)
check('drawer container opaque', 'drawerContainerColor = opaqueOver(' in drawer)

print("== 5 frame-skip entry paths ==")
check('theme editor settings LazyColumn', 'LazyColumn(Modifier.weight(1f)' in dlg)
# 2.6.5.2: staged entry painted only the top half first - the editor now opens complete.
check('theme editor full first frame (no staged entry, picture preloaded)',
      'entryStage' not in dlg and 'UserTheme.preloadPicture(context' in home)
check('theme state isolated in overlay host', 'UserThemeOverlayHost' in home
      and 'userThemeOpenState' in home)
check('theme dialog appearance LazyColumn (460dp)',
      '"appearance" -> LazyColumn(Modifier.heightIn(max = 460.dp))' in dialogs)
_main = open('app/src/main/java/com/zilo1002/cangxia/MainActivity.kt', encoding='utf-8').read()
check('no system starting window before 开屏动画 (2.6.5.6)',
      'android:theme="@style/Theme.Cangxia.Launch"' in open('app/src/main/AndroidManifest.xml', encoding='utf-8').read()
      and 'windowIsTranslucent' in open('app/src/main/res/values-v30/themes.xml', encoding='utf-8').read()
      and 'setTranslucent(false)' in _main and 'setSplashScreenTheme' not in _main)
check('开屏动画 replays on every return (2.6.5.7)',
      'override fun onUserLeaveHint()' in _main and 'ownLaunchPending = true' in _main
      and 'replaySplashIfEnabled()' in _main and 'key(splashRunId)' in _main)
check('splash text input right under preview (2.6.5.5)', splash.index('item(key = "splash-preview")') < splash.index('item(key = "splash-controls-text")') < splash.index('item(key = "splash-controls-enable")'))
check('splash settings controls in first frame', 'var entryStage by remember { mutableIntStateOf(2) }' in splash)
check('splash settings LazyColumn', 'LazyColumn' in splash)
for label, path in [('about', 'app/src/main/java/com/zilo1002/cangxia/ui/about/AboutScreen.kt'),
                    ('manual', 'app/src/main/java/com/zilo1002/cangxia/ui/manual/ManualScreen.kt'),
                    ('drawer', HOME + 'HomeDrawer.kt'),
                    ('calendar', 'app/src/main/java/com/zilo1002/cangxia/ui/calendar/CalendarScreen.kt'),
                    ('trash', 'app/src/main/java/com/zilo1002/cangxia/ui/trash/TrashScreen.kt')]:
    s = read(path)
    check(f'{label} lazy list', 'LazyColumn' in s or 'LazyVerticalGrid' in s, path)
# Remaining Column+verticalScroll in entry files: only small dialogs allowed
for label, s in [('HomeDialogs', dialogs), ('Splash', splash)]:
    hits = [l.strip()[:90] for l in s.splitlines()
            if 'verticalScroll(rememberScrollState())' in l and 'import' not in l]
    check(f'{label} no all-at-once entry scroll (<=1 small dialog)', len(hits) <= 1, '; '.join(hits))

print("== 6 selection bubble ==")
check('bubble 32dp / icon 18dp', 'Modifier.size(32.dp)' in topbar and 'Modifier.size(18.dp)' in topbar)
check('bubble no stagger / no 40dp', 'index % 2' not in topbar and 'size(40.dp)' not in topbar)

print("== 7 preview completeness ==")
for page in ['user_theme_preview_home', 'user_theme_preview_menu', 'user_theme_preview_toolbar',
             'user_theme_preview_selection', 'user_theme_preview_reader']:
    check(f'preview page {page}', page in dlg)
check('toolbar preview drawn', 'fun ToolbarStylePreview(' in dlg)
styles = ['NORMAL', 'CAPSULE', 'TWO_ROW', 'TABS', 'PANEL', 'DOCK', 'SIDE', 'FAN', 'DRAG', 'DUAL']
check('all 10 toolbar styles in preview', all(f'ToolbarStyle.{s}' in dlg for s in styles),
      str([s for s in styles if f'ToolbarStyle.{s}' not in dlg]))
check('reader menu preview drawn (5 + partial / full)',
      'fun ReaderMenuPreview(' in dlg and 'items.take(6)' in dlg)
check('reader menu scroll cap 256dp in reader',
      'heightIn(max = 256.dp)' in read('app/src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt'))
check('selection preview not old 215dp box', 'height(215.dp)' not in dlg)
check('name field compact 38dp in header', '.height(38.dp)' in dlg)

print("== 8 stale assertions ==")
bad, checked = [], 0
for tf in glob.glob('app/src/test/**/*.kt', recursive=True):
    s = read(tf)
    varmap = {m.group(1): m.group(2) for m in
              re.finditer(r'val (\w+) = (?:java\.io\.)?File\("([^"]+)"\)\.readText\(\)', s)}
    for var, path in varmap.items():
        if '$' in path: continue
        full = 'app/' + path if path.startswith('src/') else path
        if not os.path.exists(full):
            bad.append(f"{tf} missing {path}"); continue
        content = read(full)
        for m in re.finditer(r'assert(True|False)\((?:[^()]|\([^()]*\))*?' + re.escape(var) +
                             r'\.contains\("((?:[^"\\]|\\.)*)"\)', s):
            lit = m.group(2).replace('\\"', '"').replace('\\\\', '\\').replace('\\n', '\n')
            if '$' in lit: continue
            checked += 1
            neg = bool(re.search(r'!\s*' + re.escape(var) + r'\.contains\("' + re.escape(m.group(2)) + r'"\)', s))
            if (lit in content) != ((m.group(1) == 'True') != neg):
                bad.append(f"{tf}:{s[:m.start()].count(chr(10))+1} {path} lit={lit[:70]}")
check(f'source-string assertions ({checked})', not bad, '; '.join(bad[:8]))

print("== 9 imports / compile risks ==")
dup, fq = [], []
for f in kt:
    lines = read(f).splitlines()
    imps = [l.strip() for l in lines if l.startswith('import ')]
    dup += [f + ' ' + k for k, v in collections.Counter(imps).items() if v > 1]
    fq += [f"{f}:{i} {l.strip()[:90]}" for i, l in enumerate(lines, 1)
           if re.search(r'\.(androidx|kotlinx)\.', l) and not l.startswith('import')]
check('no duplicate imports', not dup, '; '.join(dup[:5]))
check('no fully-qualified extension calls', not fq, '; '.join(fq[:5]))

print("== 10 strings / version ==")
counts = {}
for f in sorted(glob.glob('app/src/main/res/values*/strings.xml')):
    s = read(f); keys = re.findall(r'<string name="([^"]+)"', s); counts[f] = len(keys)
    dups = [k for k, v in collections.Counter(keys).items() if v > 1]
    raw = [l for l in s.splitlines() if '<string' in l and "'" in l and "\\'" not in l]
    check(f'strings {os.path.basename(os.path.dirname(f))}', not dups and not raw,
          f'dup={dups} raw={raw[:2]}')
check('strings counts equal (6 locales)', len(set(counts.values())) == 1 and len(counts) == 6, str(counts))
gradle = read('app/build.gradle.kts')
vn = re.search(r'versionName = "([^"]+)"', gradle).group(1)
vc = re.search(r'versionCode = (\d+)', gradle).group(1)
check('version consistency', f'Version-{vn}-blue' in read('README.md')
      and f'## {vn} ' in read('CHANGELOG.md'), f'{vn}/{vc}')

print("== 11 Gitee keep-5 ==")
warn('Gitee keep latest 5',
     'After publishing, delete Gitee APK attachments older than latest 5 '
     'releases (keep releases/source/fonts-1). Manual, no multi-select.')

check('splash preview cover sync first frame', 'SplashPreload.preloadSync(context, cfg.copy(enabled = true))' in splash)
check('splash preview cover above TextureView until first frame', 'if (!smallFirstFrame) SplashAdaptiveImage(cover' in splash and 'onFirstFrame = { smallFirstFrame = true }' in splash)
check('splash preview no black empty shell', 'previewPicture == null && cfg.file.isNotEmpty()) CangxiaBackground' in splash)
check('exit instant swap', 'enableOnBackInvokedCallback="false"' in read('app/src/main/AndroidManifest.xml'))
print(f"\n{'ALL PASS' if not fails else str(len(fails)) + ' FAILURES'}"
      f" + {len(warns)} WARN (version {vn}/{vc})")
if fails: print("FAILURES:", '; '.join(fails))
sys.exit(1 if fails else 0)

