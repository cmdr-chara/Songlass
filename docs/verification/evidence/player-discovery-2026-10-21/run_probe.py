#!/usr/bin/env python3
"""Compile real AppState/AppGraph sources; never invokes Gradle or edits the repository."""
import hashlib
import json
import os
from datetime import datetime, timezone
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parent
REPO = Path('/workspace/scratch/e55e70f54e30/Songlass')
PREVIOUS = Path('/workspace/scratch/29795b3c4745')
TOOLCHAIN = PREVIOUS / 'toolchain'
CACHE = TOOLCHAIN / 'gradle-home/caches/modules-2/files-2.1'
JAVA = TOOLCHAIN / 'jdk-17.0.20.1+1/bin/java'
ANDROID = TOOLCHAIN / 'android-sdk/platforms/android-37.0/android.jar'
CORE = PREVIOUS / 'evidence/appgraph-jvm-2026-10-21/audit2-persistence-879/core-classes.jar'
SHARED = Path('/tmp/songlass-build-29795b3/shared/intermediates/compile_library_classes_jar/androidMain/bundleAndroidMainClassesToCompileJar/classes.jar')
label = sys.argv[1]
assert label.replace('-', '').replace('_', '').isalnum()
out = ROOT / label
out.mkdir(exist_ok=False)
snapshot = out / 'sources'
snapshot.mkdir()
deps = out / 'dependencies'
deps.mkdir()

def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def jar(package, version):
    return next((CACHE / package / version).glob('*/*.jar'))

production = []
compile_sources = []
for relative in [
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/AppGraph.kt',
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/demo/SampleLibrary.kt',
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/AppState.kt',
    'core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/queue/UpcomingQueue.kt',
]:
    source = REPO / relative
    target = snapshot / source.name
    target.write_bytes(source.read_bytes())
    production.append({'path': relative, 'sha256': digest(target), 'snapshot': str(target), 'compiled': True})
    compile_sources.append(target)

for relative in [
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/SettingsSearchNavigation.kt',
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/SettingsScreen.kt',
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/SearchScreen.kt',
    'shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/PlaylistScreens.kt',
    'theme-liquidglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/liquidglass/Sheets.kt',
    'theme-liquidglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/liquidglass/Look.kt',
    'theme-materialglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/materialglass/MaterialLook.kt',
    'theme-miuix/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/miuix/MiuixPanels.kt',
    'theme-miuix/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/miuix/MiuixComponents.kt',
]:
    source = REPO / relative
    target = snapshot / source.name
    target.write_bytes(source.read_bytes())
    production.append({'path': relative, 'sha256': digest(target), 'snapshot': str(target), 'compiled': False})

for name in ['AutoEqPlatformProbeStub.kt', 'PlayerDiscoveryProbe.kt']:
    target = snapshot / name
    shutil.copyfile(ROOT / name, target)
    compile_sources.append(target)

core = deps / 'core-classes.jar'
support = deps / 'shared-production-support.jar'
shutil.copyfile(CORE, core)
shutil.copyfile(SHARED, support)

stdlib = jar('org.jetbrains.kotlin/kotlin-stdlib', '2.4.21')
coroutines = jar('org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm', '1.11.0')
tests = jar('org.jetbrains.kotlinx/kotlinx-coroutines-test-jvm', '1.11.0')
annotations = jar('org.jetbrains/annotations', '23.0.0')
collection = jar('androidx.collection/collection-jvm', '1.6.0')
runtime = [core, support, stdlib, coroutines, tests, annotations, collection, ANDROID]
aar_records = []
for group in ['androidx.compose.runtime', 'androidx.compose.foundation', 'androidx.compose.ui', 'androidx.compose.animation']:
    for aar in sorted((CACHE / group).glob('*/1.12.1/*/*.aar')):
        if any(unneeded in aar.parent.parent.parent.name for unneeded in ['tooling', 'test', 'inspection']):
            continue
        with zipfile.ZipFile(aar) as archive:
            if 'classes.jar' not in archive.namelist():
                continue
            target = deps / (group + '-' + aar.parent.parent.parent.name + '.jar')
            target.write_bytes(archive.read('classes.jar'))
        runtime.append(target)
        aar_records.append({'source': str(aar), 'source_sha256': digest(aar), 'classes': str(target), 'classes_sha256': digest(target)})

compiler_cp = os.pathsep.join(map(str, [
    jar('org.jetbrains.kotlin/kotlin-compiler-embeddable', '2.4.21'), stdlib,
    jar('org.jetbrains.kotlin/kotlin-script-runtime', '2.4.21'),
    jar('org.jetbrains.kotlin/kotlin-reflect', '2.4.10'),
    jar('org.jetbrains.kotlin/kotlin-daemon-embeddable', '2.4.21'),
    coroutines, annotations,
]))
runtime_cp = os.pathsep.join(map(str, runtime))
compile_cmd = [str(JAVA), '-Xmx768m', '-XX:ActiveProcessorCount=2', '-cp', compiler_cp,
    'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler', '-no-stdlib', '-no-reflect', '-jvm-target', '17',
    '-Xfriend-paths=' + str(support), '-classpath', runtime_cp,
    '-d', str(out / 'probe.jar'), *map(str, compile_sources)]
run_cmd = [str(JAVA), '-Xmx256m', '-XX:ActiveProcessorCount=2', '-cp',
    str(out / 'probe.jar') + os.pathsep + runtime_cp, 'PlayerDiscoveryProbeKt']
conditions = {
    'snapshot_time_utc': datetime.now(timezone.utc).isoformat(),
    'purpose': 'Actual AppState prompt authorization and borrowed player settings navigation. No renderer or native UI execution.',
    'production_sources': production,
    'core_input': str(CORE), 'core_sha256': digest(core),
    'shared_support_input': str(SHARED), 'shared_support_sha256': digest(support),
    'shared_support_scope': 'Unmodified compiled production SettingsSearchSession, SettingsPane, SettingsFocusRequest, SettingsDurationDraft, SearchFilter and their helper code. New AppState/AppGraph classes are compiled from current source and precede this jar at runtime.',
    'runtime_jars': {str(p): digest(p) for p in runtime},
    'aar_extractions': aar_records,
    'harness_sources': {p.name: digest(p) for p in compile_sources if p.name.endswith('Probe.kt') or 'Stub' in p.name},
    'runner_sha256': digest(Path(__file__)),
    'source_checker_sha256': digest(ROOT / 'check_sources.py'),
    'compile': compile_cmd, 'run': run_cmd,
    'seams': ['MusicSource returns fixed fictional stable-ID tracks', 'AudioPlayer delegates to production FakeAudioPlayer; prevents only the demo ticker', 'AutoEQ platform factory returns production repository with throwing unused catalog/network callbacks'],
    'android_api_stub_usage': 'Linking only. Native Android APIs, rendering, keyboard and lifecycle are not exercised.',
    'native': False,
}
(out / 'conditions.json').write_text(json.dumps(conditions, indent=2) + '\n')
shutil.copyfile(ROOT / 'check_sources.py', snapshot / 'check_sources.py')
with (out / 'source-assertions.log').open('w') as log:
    source_checked = subprocess.run([sys.executable, str(snapshot / 'check_sources.py'), str(snapshot)], stdout=log, stderr=subprocess.STDOUT, timeout=10)
if source_checked.returncode:
    print((out / 'source-assertions.log').read_text())
with (out / 'compile.log').open('w') as log:
    compiled = subprocess.run(compile_cmd, stdout=log, stderr=subprocess.STDOUT, timeout=90)
if compiled.returncode:
    print((out / 'compile.log').read_text())
    (out / 'result.json').write_text(json.dumps({'compile_exit': compiled.returncode, 'run_exit': None, 'native': False}, indent=2)+'\n')
    raise SystemExit(compiled.returncode)
with (out / 'run.log').open('w') as log:
    ran = subprocess.run(run_cmd, stdout=log, stderr=subprocess.STDOUT, timeout=90)
text = (out / 'run.log').read_text()
unchanged = all(digest(REPO / p['path']) == p['sha256'] for p in production)
result = {'compile_exit': compiled.returncode, 'run_exit': ran.returncode,
    'passed': sum(line.startswith('PASS ') for line in text.splitlines()),
    'failed': sum(line.startswith('FAIL ') for line in text.splitlines()),
    'source_assertions_exit': source_checked.returncode,
    'production_sources_unchanged_during_probe': unchanged, 'native': False}
(out / 'result.json').write_text(json.dumps(result, indent=2)+'\n')
print(text)
print(json.dumps(result))
raise SystemExit(ran.returncode or source_checked.returncode or (0 if unchanged else 2))
