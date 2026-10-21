#!/usr/bin/env python3
"""Narrow source assertions only: these do not execute theme UI or keyboard callbacks."""
import json
from pathlib import Path
import re
import sys

folder = Path(sys.argv[1])
read = lambda name: (folder / name).read_text()
sheets = read('Sheets.kt')
panels = read('MiuixPanels.kt')
components = read('MiuixComponents.kt')
playlists = read('PlaylistScreens.kt')
state = read('AppState.kt')
look = read('Look.kt')
material = read('MaterialLook.kt')

def between(text, first, last):
    return text.split(first, 1)[1].split(last, 1)[0]

prompt = between(sheets, 'internal fun LiquidGlassPromptSheet(', 'private fun ActionSheetContent(')
host = between(sheets, 'internal fun LiquidGlassActionSheet(', 'internal fun LiquidGlassPromptSheet(')
floating = between(sheets, 'private fun ActionSheetContent(', 'private fun BottomSheetContent(')
bottom = sheets.split('private fun BottomSheetContent(', 1)[1]
miuix_prompt = panels.split('internal fun MiuixPrompt(', 1)[1]
field = between(components, 'internal fun MiuixField(', 'internal fun MiuixVolume(')

checks = []
def check(name, success, explanation):
    checks.append({'name': name, 'passed': bool(success), 'kind': 'source_assertion_only', 'evidence': explanation})

check('current prompt identity is captured by shared callback',
      'val prompt = state.playlistPrompt ?: lastPrompt' in playlists and
      'state.confirmPlaylistName(prompt, name)' in playlists and
      'onDismiss = state::closePlaylistPrompt' in playlists,
      'PlaylistScreens uses live prompt when visible and keeps dismissal as a separate callback.')
check('equal prompt replacement uses referential state policy',
      'mutableStateOf<PlaylistPrompt?>(null, referentialEqualityPolicy())' in state,
      'AppState stores prompt identity with referentialEqualityPolicy; runtime replacement case is separate.')
check('Liquid submit guards visibility and blank text then confirms before dismissal',
      re.search(r'fun confirm\(\)\s*\{\s*if \(visible && text\.isNotBlank\(\)\)\s*\{\s*(?://[^\n]*\n\s*)?onConfirm\(text\.trim\(\)\)\s*onDismiss\(\)', prompt),
      'LiquidGlassPromptSheet.confirm performs onConfirm(text.trim()) before onDismiss().')
check('Liquid button and IME invoke the same confirmation helper',
      'SheetAction(confirmLabel, null) { confirm() }' in prompt and
      'KeyboardActions(onDone = { confirm() })' in prompt and 'imeAction = ImeAction.Done' in prompt,
      'Button and IME are both wired to confirm(); IME dispatch is not executed by this probe.')
check('Liquid prompt suppresses host premature dismissal',
      'dismissOnAction = false' in prompt,
      'Prompt opts out of generic host action dismissal so its own helper controls ordering.')
check('Liquid host forwards prompt dismissal flag in both tint branches',
      host.count('dismissOnAction = dismissOnAction') == 2,
      'Both tinted and untinted calls forward dismissOnAction to ActionSheetContent.')
check('floating and bottom host rows both honor dismissal flag',
      all(re.search(r'if \(dismissOnAction\) onDismiss\(\)\s*action\.onClick\(\)', section) for section in (floating, bottom)) and
      'scroll, dismissOnAction)' in floating,
      'Floating rows and bottom-sheet rows gate onDismiss; bottom-sheet call receives the flag.')
check('generic action sheets retain their default dismissal order',
      'dismissOnAction: Boolean = true' in host and 'dismissOnAction: Boolean = true' in floating,
      'Only the prompt opts out; generic host default remains true.')
check('Miuix submit guards visibility and blank text then confirms before dismissal',
      re.search(r'fun submit\(\)\s*\{\s*if \(visible && text\.isNotBlank\(\)\)\s*\{\s*confirm\(text\.trim\(\)\)\s*dismiss\(\)', miuix_prompt),
      'MiuixPrompt.submit performs confirm(text.trim()) before dismiss().')
check('Miuix button and IME share submit and blank button is disabled',
      'KeyboardActions(onDone = { submit() })' in miuix_prompt and
      'ImeAction.Done' in miuix_prompt and
      re.search(r'MiuixAction\(confirmLabel, null, ::submit,[^\n]*enabled = text\.isNotBlank\(\)', miuix_prompt),
      'Button uses ::submit, IME uses submit(), and button enabled state rejects blank text.')
check('Miuix field forwards keyboard options and actions to native field',
      'keyboardOptions = keyboardOptions, keyboardActions = keyboardActions' in field,
      'The wrapper passes both supplied keyboard arguments to NativeField.')
check('Material inherits Liquid prompt and selects bottom-sheet branch',
      'internal class MaterialLook(private val base: SeaPalette) : GlassLook' in material and
      'override val bottomSheets: Boolean get() = true' in material and
      'fun PromptSheet(' not in material and
      'LiquidGlassPromptSheet(visible, title, initialText, placeholder, confirmLabel, cancelLabel, onConfirm, onDismiss)' in look,
      'MaterialLook has no PromptSheet override; GlassLook delegates to LiquidGlassPromptSheet.')

result = {'kind': 'source_assertions_only_no_ui_execution', 'passed': sum(c['passed'] for c in checks),
          'failed': sum(not c['passed'] for c in checks), 'checks': checks}
(folder.parent / 'source-assertions.json').write_text(json.dumps(result, indent=2) + '\n')
for item in checks:
    print(('PASS-SOURCE ' if item['passed'] else 'FAIL-SOURCE ') + item['name'])
raise SystemExit(0 if not result['failed'] else 1)
