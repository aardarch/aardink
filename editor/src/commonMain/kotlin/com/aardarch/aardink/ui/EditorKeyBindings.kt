/*
 * Copyright 2026 Aardarch
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aardarch.aardink.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.aardarch.aardink.core.EditorCommand
import com.aardarch.aardink.platform.PlatformInfo

/**
 * A key with its modifiers, as Monaco names them: [ctrlCmd] is Cmd on macOS and Ctrl elsewhere,
 * [winCtrl] is Ctrl on every platform. One stroke of an [EditorKeyBinding].
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Immutable
public data class KeyChord(
    val key: Key,
    val ctrlCmd: Boolean = false,
    val shift: Boolean = false,
    val alt: Boolean = false,
    val winCtrl: Boolean = false,
) {
    /** Whether [event], a key going down, is this chord, with no other modifier held. */
    public fun matches(event: KeyEvent): Boolean = matches(event, PlatformInfo.isMacOs)

    internal fun matches(event: KeyEvent, isMac: Boolean): Boolean {
        if (event.type != KeyEventType.KeyDown || event.key != key) return false
        val wantCtrl = if (isMac) winCtrl else ctrlCmd || winCtrl
        val wantMeta = isMac && ctrlCmd
        return event.isCtrlPressed == wantCtrl && event.isMetaPressed == wantMeta &&
            event.isShiftPressed == shift && event.isAltPressed == alt
    }

    override fun toString(): String = buildString {
        if (ctrlCmd) append("CtrlCmd+")
        if (winCtrl) append("WinCtrl+")
        if (shift) append("Shift+")
        if (alt) append("Alt+")
        append(key)
    }

    public companion object {
        /**
         * A chord from text as Monaco's keybinding labels and Electron's accelerators write it:
         * `"CtrlCmd+S"`, `"Shift+F8"`, `"Ctrl+Alt+Enter"`, `"Mod+K"`. `CtrlCmd`, `CmdOrCtrl`, `Mod`
         * and `Cmd` are [ctrlCmd]; `Ctrl` and `WinCtrl` are [winCtrl]. Null for text it cannot read.
         */
        public fun parse(text: String): KeyChord? {
            var ctrlCmd = false
            var shift = false
            var alt = false
            var winCtrl = false
            var key: Key? = null
            for (part in text.split('+').map { it.trim() }.filter { it.isNotEmpty() }) {
                when (part.lowercase()) {
                    "ctrlcmd", "cmdorctrl", "mod", "cmd", "command" -> ctrlCmd = true
                    "ctrl", "control", "winctrl" -> winCtrl = true
                    "shift" -> shift = true
                    "alt", "option", "opt" -> alt = true
                    else -> key = keyNamed(part) ?: return null
                }
            }
            return KeyChord(key ?: return null, ctrlCmd, shift, alt, winCtrl)
        }

        private fun keyNamed(name: String): Key? {
            if (name.length == 1) {
                val c = name[0].uppercaseChar()
                if (c in 'A'..'Z') return LETTER_KEYS[c - 'A']
                if (c in '0'..'9') return DIGIT_KEYS[c - '0']
                PUNCTUATION_KEYS[c]?.let { return it }
            }
            val lower = name.lowercase()
            if (lower.startsWith("f")) lower.drop(1).toIntOrNull()?.let { n -> if (n in 1..12) return FUNCTION_KEYS[n - 1] }
            return NAMED_KEYS[lower]
        }
    }
}

/**
 * A key (or two keys in a row, a chord such as Ctrl+K Ctrl+C) and the command it runs. In
 * [EditorOptions.keyBindings] a binding with a null [command] removes the editor's own binding of
 * those keys, which then do what they do without one (a letter types).
 *
 * Construct it, and call `copy`, with named arguments: their order is not covered (`docs/API_STABILITY.md`).
 */
@Immutable
public data class EditorKeyBinding(val chord: List<KeyChord>, val command: EditorCommand?) {
    public constructor(key: KeyChord, command: EditorCommand?) : this(listOf(key), command)

    init {
        require(chord.size in 1..2) { "a binding is one key or a chord of two, not ${chord.size}" }
    }
}

/**
 * The editor's own keys for its commands, as data a host can show (a menu's shortcuts) and copy:
 * [EditorOptions.keyBindings] adds to them and overrides them. Moving the caret, typing, the
 * clipboard, Enter, Escape and Tab's indenting are the editor's fixed keys and not listed. A binding
 * whose command cannot run now leaves its key to them: Tab runs
 * [EditorCommand.AcceptInlineCompletion] only while ghost text shows, and indents otherwise, and
 * Escape runs [EditorCommand.DismissInlineCompletion] only while ghost text shows, and otherwise
 * closes what else is open. A null binding of Tab or Escape takes the key away whole, as it did
 * before either had a binding: Tab no longer indents, and every Escape goes to the host. To dismiss
 * with another key, bind it to [EditorCommand.DismissInlineCompletion] beside Escape.
 */
public object EditorKeyBindings {

    /** The bindings for the platform the editor runs on: Cmd for Ctrl on macOS, as VS Code's. */
    public val Default: List<EditorKeyBinding>
        get() = defaults(PlatformInfo.isMacOs)

    internal fun defaults(isMac: Boolean): List<EditorKeyBinding> = if (isMac) MAC else OTHERS

    private fun bind(key: KeyChord, command: EditorCommand) = EditorKeyBinding(key, command)

    private fun chordK(second: Key, command: EditorCommand) =
        EditorKeyBinding(listOf(KeyChord(Key.K, ctrlCmd = true), KeyChord(second, ctrlCmd = true)), command)

    private fun common(isMac: Boolean): List<EditorKeyBinding> = buildList {
        add(bind(KeyChord(Key.Z, ctrlCmd = true), EditorCommand.Undo))
        add(bind(KeyChord(Key.Z, ctrlCmd = true, shift = true), EditorCommand.Redo))
        if (!isMac) add(bind(KeyChord(Key.Y, ctrlCmd = true), EditorCommand.Redo))
        add(bind(KeyChord(Key.Slash, ctrlCmd = true), EditorCommand.ToggleComment))
        add(bind(KeyChord(Key.L, ctrlCmd = true, shift = true), EditorCommand.SelectAllOccurrences))
        add(bind(KeyChord(Key.F, ctrlCmd = true), EditorCommand.ShowFind))
        add(bind(KeyChord(Key.H, ctrlCmd = true), EditorCommand.ShowReplace))
        add(bind(KeyChord(Key.F, ctrlCmd = true, shift = true), EditorCommand.SearchWorkspace))
        add(bind(KeyChord(Key.G, ctrlCmd = true), EditorCommand.GoToLine))
        add(bind(KeyChord(Key.Spacebar, winCtrl = true), EditorCommand.TriggerSuggest))
        add(bind(KeyChord(Key.F12), EditorCommand.GoToDefinition))
        add(bind(KeyChord(Key.F12, shift = true), EditorCommand.FindReferences))
        add(bind(KeyChord(Key.F8), EditorCommand.NextProblem))
        add(bind(KeyChord(Key.F8, shift = true), EditorCommand.PreviousProblem))
        add(bind(KeyChord(Key.F7), EditorCommand.NextChange))
        add(bind(KeyChord(Key.F7, shift = true), EditorCommand.PreviousChange))
        add(bind(KeyChord(Key.F2), EditorCommand.Rename))
        add(bind(KeyChord(Key.Period, ctrlCmd = true), EditorCommand.ShowCodeActions))
        add(bind(KeyChord(Key.O, ctrlCmd = true, shift = true), EditorCommand.GoToSymbol))
        if (isMac) {
            add(bind(KeyChord(Key.DirectionRight, ctrlCmd = true, winCtrl = true, shift = true), EditorCommand.ExpandSelection))
            add(bind(KeyChord(Key.DirectionLeft, ctrlCmd = true, winCtrl = true, shift = true), EditorCommand.ShrinkSelection))
            add(bind(KeyChord(Key.LeftBracket, ctrlCmd = true, alt = true), EditorCommand.Fold))
            add(bind(KeyChord(Key.RightBracket, ctrlCmd = true, alt = true), EditorCommand.Unfold))
        } else {
            add(bind(KeyChord(Key.DirectionRight, shift = true, alt = true), EditorCommand.ExpandSelection))
            add(bind(KeyChord(Key.DirectionLeft, shift = true, alt = true), EditorCommand.ShrinkSelection))
            add(bind(KeyChord(Key.LeftBracket, ctrlCmd = true, shift = true), EditorCommand.Fold))
            add(bind(KeyChord(Key.RightBracket, ctrlCmd = true, shift = true), EditorCommand.Unfold))
            add(bind(KeyChord(Key.DirectionUp, winCtrl = true), EditorCommand.ScrollLines(-1)))
            add(bind(KeyChord(Key.DirectionDown, winCtrl = true), EditorCommand.ScrollLines(1)))
        }
        add(chordK(Key.Zero, EditorCommand.FoldAll))
        add(chordK(Key.J, EditorCommand.UnfoldAll))
        add(chordK(Key.One, EditorCommand.FoldLevel(1)))
        add(chordK(Key.Two, EditorCommand.FoldLevel(2)))
        add(chordK(Key.Three, EditorCommand.FoldLevel(3)))
        add(chordK(Key.Four, EditorCommand.FoldLevel(4)))
        add(chordK(Key.Five, EditorCommand.FoldLevel(5)))
        add(chordK(Key.C, EditorCommand.AddLineComment))
        add(chordK(Key.U, EditorCommand.RemoveLineComment))
        add(chordK(Key.D, EditorCommand.SkipOccurrence))
        add(chordK(Key.X, EditorCommand.TrimTrailingWhitespace))
        add(bind(KeyChord(Key.J, winCtrl = true), EditorCommand.JoinLines))
        add(bind(KeyChord(Key.Backslash, ctrlCmd = true, shift = true), EditorCommand.JumpToBracket))
        add(bind(KeyChord(Key.U, ctrlCmd = true), EditorCommand.CursorUndo))
        add(bind(KeyChord(Key.F2, ctrlCmd = true), EditorCommand.ChangeAllOccurrences))
        add(bind(KeyChord(Key.I, shift = true, alt = true), EditorCommand.CursorsAtLineEnds))
        add(bind(KeyChord(Key.A, shift = true, alt = true), EditorCommand.BlockComment))
        add(bind(KeyChord(Key.Enter, ctrlCmd = true), EditorCommand.InsertLineBelow))
        add(bind(KeyChord(Key.Enter, ctrlCmd = true, shift = true), EditorCommand.InsertLineAbove))
        add(bind(KeyChord(Key.L, ctrlCmd = true), EditorCommand.SelectLine))
        add(bind(KeyChord(Key.Equals, ctrlCmd = true), EditorCommand.ZoomIn))
        add(bind(KeyChord(Key.Equals, ctrlCmd = true, shift = true), EditorCommand.ZoomIn))
        add(bind(KeyChord(Key.NumPadAdd, ctrlCmd = true), EditorCommand.ZoomIn))
        add(bind(KeyChord(Key.Minus, ctrlCmd = true), EditorCommand.ZoomOut))
        add(bind(KeyChord(Key.NumPadSubtract, ctrlCmd = true), EditorCommand.ZoomOut))
        add(bind(KeyChord(Key.Zero, ctrlCmd = true), EditorCommand.ZoomReset))
        add(bind(KeyChord(Key.Tab), EditorCommand.AcceptInlineCompletion))
        add(
            bind(
                if (isMac) KeyChord(Key.M, winCtrl = true, shift = true) else KeyChord(Key.M, ctrlCmd = true),
                EditorCommand.ToggleTabFocusMode,
            ),
        )
        add(bind(KeyChord(Key.Escape), EditorCommand.DismissInlineCompletion))
        add(bind(KeyChord(Key.RightBracket, alt = true), EditorCommand.CycleInlineCompletion(forward = true)))
        add(bind(KeyChord(Key.LeftBracket, alt = true), EditorCommand.CycleInlineCompletion(forward = false)))
        add(bind(KeyChord(Key.DirectionUp, alt = true), EditorCommand.MoveLines(down = false)))
        add(bind(KeyChord(Key.DirectionDown, alt = true), EditorCommand.MoveLines(down = true)))
        add(bind(KeyChord(Key.DirectionUp, shift = true, alt = true), EditorCommand.CopyLines(down = false)))
        add(bind(KeyChord(Key.DirectionDown, shift = true, alt = true), EditorCommand.CopyLines(down = true)))
        add(bind(KeyChord(Key.K, ctrlCmd = true, shift = true), EditorCommand.DeleteLines))
        // By word with Option on macOS; Shift changes nothing, as in VS Code.
        for (shift in listOf(false, true)) {
            add(bind(KeyChord(Key.Backspace, ctrlCmd = !isMac, shift = shift, alt = isMac), EditorCommand.DeleteWord(forward = false)))
            add(bind(KeyChord(Key.Delete, ctrlCmd = !isMac, shift = shift, alt = isMac), EditorCommand.DeleteWord(forward = true)))
        }
        add(bind(KeyChord(Key.DirectionUp, ctrlCmd = true, alt = true), EditorCommand.AddCursor(below = false)))
        add(bind(KeyChord(Key.DirectionDown, ctrlCmd = true, alt = true), EditorCommand.AddCursor(below = true)))
        add(bind(KeyChord(Key.D, ctrlCmd = true), EditorCommand.AddNextOccurrence))
        add(bind(KeyChord(Key.A, ctrlCmd = true), EditorCommand.SelectAll))
        add(bind(KeyChord(Key.F3), EditorCommand.FindNext))
        add(bind(KeyChord(Key.F3, shift = true), EditorCommand.FindPrevious))
        add(bind(KeyChord(Key.F1), EditorCommand.ShowCommandPalette))
        add(bind(KeyChord(Key.P, ctrlCmd = true, shift = true), EditorCommand.ShowCommandPalette))
    }

    private val MAC = common(isMac = true)
    private val OTHERS = common(isMac = false)
}

/**
 * The keys that run [command] as a menu shows them (`Ctrl+Shift+P`, `⇧⌘P`), by [host]'s bindings and
 * then the editor's own; null when none does. A binding whose keys an earlier one takes does not count.
 */
internal fun shortcutLabel(command: EditorCommand, host: List<EditorKeyBinding>, isMac: Boolean): String? {
    // On a Mac Ctrl and Cmd are two keys; elsewhere both of a chord's names for Ctrl are one.
    fun KeyChord.pressed() = if (isMac) this else copy(ctrlCmd = ctrlCmd || winCtrl, winCtrl = false)
    val taken = HashSet<List<KeyChord>>()
    for (binding in host + EditorKeyBindings.defaults(isMac)) {
        val keys = binding.chord.map { it.pressed() }
        if (keys.take(1) in taken || !taken.add(keys)) continue
        if (binding.command == command) return keys.joinToString(" ") { it.label(isMac) }
    }
    // The one command whose key is still a fixed one.
    if (command == EditorCommand.Format || command == EditorCommand.FormatSelection) {
        return KeyChord(Key.F, shift = true, alt = true).takeIf { listOf(it) !in taken }?.label(isMac)
    }
    return null
}

private fun KeyChord.label(isMac: Boolean): String {
    val name = KEY_LABELS[key] ?: key.toString().removePrefix("Key: ")
    return buildString {
        if (isMac) {
            if (winCtrl) append('⌃')
            if (alt) append('⌥')
            if (shift) append('⇧')
            if (ctrlCmd) append('⌘')
        } else {
            if (ctrlCmd) append("Ctrl+")
            if (shift) append("Shift+")
            if (alt) append("Alt+")
        }
        append(name)
    }
}

/**
 * What a key does by the bindings: run a command, start a chord, or nothing because a host
 * removed the binding. Found by [resolveKeyBinding].
 */
internal sealed class KeyBindingMatch {
    class Run(val command: EditorCommand) : KeyBindingMatch()

    /** The first key of a chord: wait for the second. */
    class ChordStarted(val first: KeyChord) : KeyBindingMatch()

    /** A binding with no command: the key does what it does without one. */
    data object Unbound : KeyBindingMatch()
}

/**
 * What [event] does by [bindings] (the host's first, then [EditorKeyBindings.Default]): when
 * [pending] is the first key of a chord, as its second key; otherwise as a key of its own or the
 * start of a chord. The second key of a chord may be pressed with or without Ctrl (Cmd), as
 * VS Code allows. Null when no binding has the key.
 */
internal fun resolveKeyBinding(bindings: List<EditorKeyBinding>, event: KeyEvent, isMac: Boolean, pending: KeyChord?): KeyBindingMatch? {
    if (pending != null) {
        val binding = bindings.firstOrNull { binding ->
            binding.chord.size == 2 && binding.chord[0] == pending &&
                (binding.chord[1].matches(event, isMac) || binding.chord[1].copy(ctrlCmd = !binding.chord[1].ctrlCmd).matches(event, isMac))
        } ?: return null
        return binding.command?.let { KeyBindingMatch.Run(it) } ?: KeyBindingMatch.Unbound
    }
    for (binding in bindings) {
        if (!binding.chord[0].matches(event, isMac)) continue
        return when {
            binding.chord.size == 2 -> KeyBindingMatch.ChordStarted(binding.chord[0])
            binding.command == null -> KeyBindingMatch.Unbound
            else -> KeyBindingMatch.Run(binding.command)
        }
    }
    return null
}

private val LETTER_KEYS = listOf(
    Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
    Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
)
private val DIGIT_KEYS = listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
private val FUNCTION_KEYS = listOf(Key.F1, Key.F2, Key.F3, Key.F4, Key.F5, Key.F6, Key.F7, Key.F8, Key.F9, Key.F10, Key.F11, Key.F12)
private val PUNCTUATION_KEYS = mapOf(
    ';' to Key.Semicolon, '=' to Key.Equals, ',' to Key.Comma, '-' to Key.Minus, '.' to Key.Period, '/' to Key.Slash,
    '`' to Key.Grave, '[' to Key.LeftBracket, '\\' to Key.Backslash, ']' to Key.RightBracket, '\'' to Key.Apostrophe,
)
private val KEY_LABELS: Map<Key, String> = buildMap {
    LETTER_KEYS.forEachIndexed { i, key -> put(key, ('A' + i).toString()) }
    DIGIT_KEYS.forEachIndexed { i, key -> put(key, i.toString()) }
    FUNCTION_KEYS.forEachIndexed { i, key -> put(key, "F${i + 1}") }
    for ((char, key) in PUNCTUATION_KEYS) put(key, char.toString())
    put(Key.DirectionLeft, "←")
    put(Key.DirectionRight, "→")
    put(Key.DirectionUp, "↑")
    put(Key.DirectionDown, "↓")
    put(Key.Enter, "Enter")
    put(Key.Escape, "Escape")
    put(Key.Tab, "Tab")
    put(Key.Spacebar, "Space")
    put(Key.Backspace, "Backspace")
    put(Key.Delete, "Delete")
    put(Key.Insert, "Insert")
    put(Key.MoveHome, "Home")
    put(Key.MoveEnd, "End")
    put(Key.PageUp, "PageUp")
    put(Key.PageDown, "PageDown")
    put(Key.NumPadAdd, "+")
    put(Key.NumPadSubtract, "-")
}
private val NAMED_KEYS = mapOf(
    "enter" to Key.Enter, "return" to Key.Enter, "escape" to Key.Escape, "esc" to Key.Escape, "tab" to Key.Tab,
    "space" to Key.Spacebar, "backspace" to Key.Backspace, "delete" to Key.Delete, "insert" to Key.Insert,
    "home" to Key.MoveHome, "end" to Key.MoveEnd, "pageup" to Key.PageUp, "pagedown" to Key.PageDown,
    "left" to Key.DirectionLeft, "leftarrow" to Key.DirectionLeft,
    "right" to Key.DirectionRight, "rightarrow" to Key.DirectionRight,
    "up" to Key.DirectionUp, "uparrow" to Key.DirectionUp, "down" to Key.DirectionDown, "downarrow" to Key.DirectionDown,
)
