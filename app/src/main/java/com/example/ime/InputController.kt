package com.example.ime

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import com.example.data.InputContextSnapshot
import com.example.data.PredictionSuggestion

enum class KeyboardAction {
    BACKSPACE,
    DELETE,
    TAB,
    ENTER,
    SPACE,
    ESC,
    DELETE_WORD,
    DELETE_LINE,
    COPY,
    CUT,
    PASTE,
    SELECT_ALL,
    UNDO,
    REDO,
    ARROW_UP,
    ARROW_DOWN,
    ARROW_LEFT,
    ARROW_RIGHT,
    HOME,
    END,
    PAGE_UP,
    PAGE_DOWN,
    PRTSC,
    SCRLK,
    PAUSE,
    MENU,
    NUMLK,
    FNLK,
    INS
}

interface KeyboardInputBridge {
    val imeAction: Int
    fun commitChar(text: String)
    fun commitEmoji(emoji: String)
    fun commitSuggestion(suggestion: PredictionSuggestion) {}
    fun performAction(action: KeyboardAction)
    fun sendFunctionKey(number: Int)
    fun copyToSystemClipboard(text: String)
    fun hideKeyboard() {}
    fun getRawKeyEventMeta(): Int = 0
}

fun imeActionFromEditorInfo(editorInfo: EditorInfo?): Int {
    if (editorInfo == null) return EditorInfo.IME_ACTION_NONE
    val noEnter = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
    if (noEnter) return EditorInfo.IME_ACTION_NONE
    return editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
}

fun isPasswordInputType(editorInfo: EditorInfo?): Boolean {
    val type = editorInfo?.inputType ?: return false
    val klass = type and InputType.TYPE_MASK_CLASS
    val variation = type and InputType.TYPE_MASK_VARIATION
    return when (klass) {
        InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}

private fun Char.isWordChar(): Boolean = isLetterOrDigit() || this == '-' || this == '\''

fun parseInputContext(beforeCursor: String, isPasswordField: Boolean): InputContextSnapshot {
    if (isPasswordField) {
        return InputContextSnapshot(beforeCursor = "", activeWord = "", previousWord = "", isPasswordField = true)
    }
    val tail = beforeCursor.takeLast(180)
    var end = tail.length
    var activeStart = end
    while (activeStart > 0 && tail[activeStart - 1].isWordChar()) {
        activeStart--
    }
    val activeWord = tail.substring(activeStart, end)
    var prevEnd = activeStart
    while (prevEnd > 0 && !tail[prevEnd - 1].isWordChar()) {
        prevEnd--
    }
    var prevStart = prevEnd
    while (prevStart > 0 && tail[prevStart - 1].isWordChar()) {
        prevStart--
    }
    val previousWord = tail.substring(prevStart, prevEnd)
    return InputContextSnapshot(
        beforeCursor = tail,
        activeWord = activeWord,
        previousWord = previousWord,
        isPasswordField = false
    )
}

fun charToKeyCode(ch: Char): Int? = when (ch.lowercaseChar()) {
    'a' -> KeyEvent.KEYCODE_A
    'b' -> KeyEvent.KEYCODE_B
    'c' -> KeyEvent.KEYCODE_C
    'd' -> KeyEvent.KEYCODE_D
    'e' -> KeyEvent.KEYCODE_E
    'f' -> KeyEvent.KEYCODE_F
    'g' -> KeyEvent.KEYCODE_G
    'h' -> KeyEvent.KEYCODE_H
    'i' -> KeyEvent.KEYCODE_I
    'j' -> KeyEvent.KEYCODE_J
    'k' -> KeyEvent.KEYCODE_K
    'l' -> KeyEvent.KEYCODE_L
    'm' -> KeyEvent.KEYCODE_M
    'n' -> KeyEvent.KEYCODE_N
    'o' -> KeyEvent.KEYCODE_O
    'p' -> KeyEvent.KEYCODE_P
    'q' -> KeyEvent.KEYCODE_Q
    'r' -> KeyEvent.KEYCODE_R
    's' -> KeyEvent.KEYCODE_S
    't' -> KeyEvent.KEYCODE_T
    'u' -> KeyEvent.KEYCODE_U
    'v' -> KeyEvent.KEYCODE_V
    'w' -> KeyEvent.KEYCODE_W
    'x' -> KeyEvent.KEYCODE_X
    'y' -> KeyEvent.KEYCODE_Y
    'z' -> KeyEvent.KEYCODE_Z
    '0' -> KeyEvent.KEYCODE_0
    '1' -> KeyEvent.KEYCODE_1
    '2' -> KeyEvent.KEYCODE_2
    '3' -> KeyEvent.KEYCODE_3
    '4' -> KeyEvent.KEYCODE_4
    '5' -> KeyEvent.KEYCODE_5
    '6' -> KeyEvent.KEYCODE_6
    '7' -> KeyEvent.KEYCODE_7
    '8' -> KeyEvent.KEYCODE_8
    '9' -> KeyEvent.KEYCODE_9
    // Cyrillic fallback shortcuts for standard combinations
    'ф' -> KeyEvent.KEYCODE_A
    'с' -> KeyEvent.KEYCODE_C
    'ч' -> KeyEvent.KEYCODE_X
    'м' -> KeyEvent.KEYCODE_V
    'я' -> KeyEvent.KEYCODE_Z
    'н' -> KeyEvent.KEYCODE_Y
    else -> null
}

fun functionKeyCode(number: Int): Int = when (number) {
    1 -> KeyEvent.KEYCODE_F1
    2 -> KeyEvent.KEYCODE_F2
    3 -> KeyEvent.KEYCODE_F3
    4 -> KeyEvent.KEYCODE_F4
    5 -> KeyEvent.KEYCODE_F5
    6 -> KeyEvent.KEYCODE_F6
    7 -> KeyEvent.KEYCODE_F7
    8 -> KeyEvent.KEYCODE_F8
    9 -> KeyEvent.KEYCODE_F9
    10 -> KeyEvent.KEYCODE_F10
    11 -> KeyEvent.KEYCODE_F11
    12 -> KeyEvent.KEYCODE_F12
    else -> KeyEvent.KEYCODE_UNKNOWN
}
