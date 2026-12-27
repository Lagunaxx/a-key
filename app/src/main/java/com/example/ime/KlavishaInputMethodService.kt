package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.widget.Toast
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.KlavishaApp
import com.example.data.KeyboardSettings
import com.example.data.KeyboardTab
import com.example.data.ModifierState
import com.example.ui.keyboard.KeyboardRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class KlavishaInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var clipboardManager: ClipboardManager
    private var modifierState by mutableStateOf(ModifierState())
    private var currentImeAction by mutableIntStateOf(EditorInfo.IME_ACTION_NONE)
    private var currentSettingsSnapshot: KeyboardSettings = KeyboardSettings()
    private var showUnicodeDialog by mutableStateOf(false)
    private var unicodeTargetSlot: Pair<Int, Int>? by mutableStateOf(null)

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager.primaryClip ?: return@OnPrimaryClipChangedListener
        if (clip.itemCount > 0) {
            val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
            if (text.isNotBlank()) {
                val repo = (application as KlavishaApp).container.clipboardRepository
                serviceScope.launch { repo.addClip(text) }
            }
        }
    }

    private val inputBridge = object : KeyboardInputBridge {
        override val imeAction: Int get() = currentImeAction

        override fun commitChar(text: String) {
            handleCommitText(text)
        }

        override fun commitEmoji(emoji: String) {
            val ic = currentInputConnection ?: return
            ic.commitText(emoji, 1)
            val repo = (application as KlavishaApp).container.settingsRepository
            serviceScope.launch { repo.recordRecentEmoji(emoji) }
        }

        override fun performAction(action: KeyboardAction) {
            handleAction(action)
        }

        override fun sendFunctionKey(number: Int) {
            val code = functionKeyCode(number)
            if (code != KeyEvent.KEYCODE_UNKNOWN) {
                sendKey(code, buildMetaState())
                clearOneShotModifiers()
            }
        }

        override fun copyToSystemClipboard(text: String) {
            val clip = ClipData.newPlainText("Клавиша", text)
            clipboardManager.setPrimaryClip(clip)
            val repo = (application as KlavishaApp).container.clipboardRepository
            serviceScope.launch { repo.addClip(text) }
        }

        override fun getRawKeyEventMeta(): Int = buildMetaState()
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(clipListener)
        val app = application as KlavishaApp
        serviceScope.launch {
            app.container.settingsRepository.settings.collect {
                currentSettingsSnapshot = it
            }
        }
    }

    private fun attachViewTreeOwners() {
        val decorView = window?.window?.decorView ?: return
        decorView.setViewTreeLifecycleOwner(this)
        decorView.setViewTreeViewModelStoreOwner(this)
        decorView.setViewTreeSavedStateRegistryOwner(this)
    }

    override fun onCreateInputView(): View {
        attachViewTreeOwners()
        val app = application as KlavishaApp
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@KlavishaInputMethodService)
            setViewTreeViewModelStoreOwner(this@KlavishaInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@KlavishaInputMethodService)
            setContent {
                val settings by app.container.settingsRepository.settings.collectAsState(initial = currentSettingsSnapshot)
                val clipboardItems by app.container.clipboardRepository.items.collectAsState(initial = emptyList())

                KeyboardRoot(
                    settings = settings,
                    modifiers = modifierState,
                    clipboardItems = clipboardItems,
                    bridge = inputBridge,
                    feedbackEngine = app.container.feedbackEngine,
                    onUpdateModifiers = { modifierState = it },
                    onUpdateSettings = { updater ->
                        serviceScope.launch {
                            app.container.settingsRepository.update(updater)
                        }
                    },
                    onAddClip = { text ->
                        serviceScope.launch { app.container.clipboardRepository.addClip(text) }
                    },
                    onTogglePinClip = { item ->
                        serviceScope.launch { app.container.clipboardRepository.togglePin(item) }
                    },
                    onDeleteClip = { id ->
                        serviceScope.launch { app.container.clipboardRepository.deleteById(id) }
                    },
                    onClearUnpinnedClips = {
                        serviceScope.launch { app.container.clipboardRepository.clearUnpinned() }
                    },
                    onShowToast = { msg ->
                        Toast.makeText(this@KlavishaInputMethodService, msg, Toast.LENGTH_SHORT).show()
                    },
                    showUnicodeDialog = showUnicodeDialog,
                    unicodeTargetSlot = unicodeTargetSlot,
                    onOpenUnicodeDialog = { slot ->
                        unicodeTargetSlot = slot
                        showUnicodeDialog = true
                    },
                    onCloseUnicodeDialog = {
                        showUnicodeDialog = false
                        unicodeTargetSlot = null
                    },
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                    )
                )
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        attachViewTreeOwners()
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachViewTreeOwners()
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
        currentImeAction = imeActionFromEditorInfo(info)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        showUnicodeDialog = false
        unicodeTargetSlot = null
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        runCatching { clipboardManager.removePrimaryClipChangedListener(clipListener) }
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildMetaState(): Int {
        var meta = 0
        if (modifierState.ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (modifierState.shift || modifierState.shiftLocked) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (modifierState.alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (modifierState.meta) meta = meta or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        if (modifierState.altGr) meta = meta or KeyEvent.META_ALT_RIGHT_ON or KeyEvent.META_ALT_ON
        if (modifierState.caps) meta = meta or KeyEvent.META_CAPS_LOCK_ON
        if (modifierState.numLock) meta = meta or KeyEvent.META_NUM_LOCK_ON
        if (modifierState.scrLock) meta = meta or KeyEvent.META_SCROLL_LOCK_ON
        return meta
    }

    private fun clearOneShotModifiers() {
        modifierState = modifierState.copy(
            ctrl = false,
            shift = false,
            alt = false,
            meta = false,
            altGr = false
        )
    }

    private fun handleCommitText(text: String) {
        val ic = currentInputConnection ?: return
        val hasShortcutMod = modifierState.ctrl || modifierState.alt || modifierState.meta
        if (hasShortcutMod && text.length == 1) {
            val code = charToKeyCode(text[0])
            if (code != null) {
                sendKey(code, buildMetaState())
                clearOneShotModifiers()
                return
            }
        }
        val selected = ic.getSelectedText(0)
        if (modifierState.insertOvr && selected.isNullOrEmpty() && text.isNotEmpty()) {
            val after = ic.getTextAfterCursor(2, 0)
            if (!after.isNullOrEmpty() && after[0] != '\n') {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    ic.deleteSurroundingTextInCodePoints(0, 1)
                } else {
                    ic.deleteSurroundingText(0, 1)
                }
            }
        }
        ic.commitText(text, 1)
        clearOneShotModifiers()
    }

    private fun handleAction(action: KeyboardAction) {
        val ic = currentInputConnection ?: return
        val meta = buildMetaState()
        when (action) {
            KeyboardAction.BACKSPACE -> {
                if (modifierState.ctrl) {
                    deletePreviousWord()
                } else {
                    val selected = ic.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText("", 1)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val before = ic.getTextBeforeCursor(4, 0)
                        if (!before.isNullOrEmpty()) {
                            ic.deleteSurroundingTextInCodePoints(1, 0)
                        } else {
                            sendKey(KeyEvent.KEYCODE_DEL, meta)
                        }
                    } else {
                        sendKey(KeyEvent.KEYCODE_DEL, meta)
                    }
                }
                clearOneShotModifiers()
            }
            KeyboardAction.DELETE -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    ic.deleteSurroundingTextInCodePoints(0, 1)
                } else {
                    sendKey(KeyEvent.KEYCODE_FORWARD_DEL, meta)
                }
                clearOneShotModifiers()
            }
            KeyboardAction.TAB -> {
                sendKey(KeyEvent.KEYCODE_TAB, meta)
                clearOneShotModifiers()
            }
            KeyboardAction.ENTER -> {
                val actionId = currentImeAction
                if (actionId in listOf(
                        EditorInfo.IME_ACTION_SEARCH,
                        EditorInfo.IME_ACTION_DONE,
                        EditorInfo.IME_ACTION_NEXT,
                        EditorInfo.IME_ACTION_SEND,
                        EditorInfo.IME_ACTION_GO
                    )
                ) {
                    ic.performEditorAction(actionId)
                } else {
                    sendKey(KeyEvent.KEYCODE_ENTER, meta)
                }
                clearOneShotModifiers()
            }
            KeyboardAction.SPACE -> {
                if (modifierState.ctrl || modifierState.alt || modifierState.meta) {
                    sendKey(KeyEvent.KEYCODE_SPACE, meta)
                } else {
                    handleCommitText(" ")
                }
                clearOneShotModifiers()
            }
            KeyboardAction.ESC -> {
                sendKey(KeyEvent.KEYCODE_ESCAPE, meta)
                clearOneShotModifiers()
            }
            KeyboardAction.DELETE_WORD -> {
                deletePreviousWord()
                clearOneShotModifiers()
            }
            KeyboardAction.DELETE_LINE -> {
                deleteCurrentLine()
                clearOneShotModifiers()
            }
            KeyboardAction.COPY -> {
                ic.performContextMenuAction(android.R.id.copy)
                sendKey(KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
                clearOneShotModifiers()
            }
            KeyboardAction.CUT -> {
                ic.performContextMenuAction(android.R.id.cut)
                clearOneShotModifiers()
            }
            KeyboardAction.PASTE -> {
                ic.performContextMenuAction(android.R.id.paste)
                clearOneShotModifiers()
            }
            KeyboardAction.SELECT_ALL -> {
                ic.performContextMenuAction(android.R.id.selectAll)
                clearOneShotModifiers()
            }
            KeyboardAction.UNDO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    ic.performContextMenuAction(android.R.id.undo)
                } else {
                    sendKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
                }
                clearOneShotModifiers()
            }
            KeyboardAction.REDO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    ic.performContextMenuAction(android.R.id.redo)
                } else {
                    sendKey(
                        KeyEvent.KEYCODE_Y,
                        KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
                    )
                }
                clearOneShotModifiers()
            }
            KeyboardAction.ARROW_UP -> { sendKey(KeyEvent.KEYCODE_DPAD_UP, meta); clearOneShotModifiers() }
            KeyboardAction.ARROW_DOWN -> { sendKey(KeyEvent.KEYCODE_DPAD_DOWN, meta); clearOneShotModifiers() }
            KeyboardAction.ARROW_LEFT -> { sendKey(KeyEvent.KEYCODE_DPAD_LEFT, meta); clearOneShotModifiers() }
            KeyboardAction.ARROW_RIGHT -> { sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, meta); clearOneShotModifiers() }
            KeyboardAction.HOME -> { sendKey(KeyEvent.KEYCODE_MOVE_HOME, meta); clearOneShotModifiers() }
            KeyboardAction.END -> { sendKey(KeyEvent.KEYCODE_MOVE_END, meta); clearOneShotModifiers() }
            KeyboardAction.PAGE_UP -> { sendKey(KeyEvent.KEYCODE_PAGE_UP, meta); clearOneShotModifiers() }
            KeyboardAction.PAGE_DOWN -> { sendKey(KeyEvent.KEYCODE_PAGE_DOWN, meta); clearOneShotModifiers() }
            KeyboardAction.PRTSC -> { sendKey(KeyEvent.KEYCODE_SYSRQ, meta); clearOneShotModifiers() }
            KeyboardAction.SCRLK -> {
                modifierState = modifierState.copy(scrLock = !modifierState.scrLock)
                sendKey(KeyEvent.KEYCODE_SCROLL_LOCK, meta)
            }
            KeyboardAction.PAUSE -> { sendKey(KeyEvent.KEYCODE_BREAK, meta); clearOneShotModifiers() }
            KeyboardAction.MENU -> { sendKey(KeyEvent.KEYCODE_MENU, meta); clearOneShotModifiers() }
            KeyboardAction.NUMLK -> {
                modifierState = modifierState.copy(numLock = !modifierState.numLock)
                sendKey(KeyEvent.KEYCODE_NUM_LOCK, meta)
            }
            KeyboardAction.FNLK -> {
                modifierState = modifierState.copy(fnLock = !modifierState.fnLock)
            }
            KeyboardAction.INS -> {
                modifierState = modifierState.copy(insertOvr = !modifierState.insertOvr)
                sendKey(KeyEvent.KEYCODE_INSERT, meta)
            }
        }
    }

    private fun deletePreviousWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        if (before.isEmpty()) {
            sendKey(KeyEvent.KEYCODE_DEL, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
            return
        }
        var end = before.length
        while (end > 0 && before[end - 1].isWhitespace()) end--
        while (end > 0 && !before[end - 1].isWhitespace()) end--
        val count = before.length - end
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
        }
    }

    private fun deleteCurrentLine() {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted?.text != null) {
            val text = extracted.text.toString()
            val pos = extracted.selectionStart.coerceIn(0, text.length)
            val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            val lineEnd = text.indexOf('\n', pos).let { if (it < 0) text.length else it + 1 }
            ic.setSelection(lineStart, lineEnd)
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(200, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(200, 0)?.toString().orEmpty()
        val delBefore = before.substringAfterLast('\n', before).length
        val delAfter = after.substringBefore('\n', after).length
        ic.deleteSurroundingText(delBefore, delAfter)
    }

    private fun sendKey(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }
}
