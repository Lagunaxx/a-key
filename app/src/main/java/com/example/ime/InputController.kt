package com.example.ime

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo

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
    fun performAction(action: KeyboardAction)
    fun sendFunctionKey(number: Int)
    fun copyToSystemClipboard(text: String)
    fun getRawKeyEventMeta(): Int = 0
}

fun imeActionFromEditorInfo(editorInfo: EditorInfo?): Int {
    if (editorInfo == null) return EditorInfo.IME_ACTION_NONE
    val noEnter = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
    if (noEnter) return EditorInfo.IME_ACTION_NONE
    return editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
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
