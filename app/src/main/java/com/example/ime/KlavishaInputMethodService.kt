package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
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
import com.example.data.InputContextSnapshot
import com.example.data.KeyboardSettings
import com.example.data.ModifierState
import com.example.data.PredictionSuggestion
import com.example.data.SuggestionKind
import com.example.ui.keyboard.KeyboardRoot
import kotlinx.coroutines.CoroutineExceptionHandler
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
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled coroutine error in IME service", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var clipboardManager: ClipboardManager
    private var modifierState by mutableStateOf(ModifierState())
    private var currentImeAction by mutableIntStateOf(EditorInfo.IME_ACTION_NONE)
    private var currentSettingsSnapshot: KeyboardSettings = KeyboardSettings()
    private var isPasswordField by mutableStateOf(false)
    private var inputContextSnapshot by mutableStateOf(InputContextSnapshot())
    private var showUnicodeDialog by mutableStateOf(false)
    private var unicodeTargetSlot: Pair<Int, Int>? by mutableStateOf(null)

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        runCatching {
            if (!::clipboardManager.isInitialized) return@runCatching
            val clip = clipboardManager.primaryClip ?: return@runCatching
            if (clip.itemCount > 0) {
                val text = clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                if (text.isNotBlank()) {
                    val repo = (application as KlavishaApp).container.clipboardRepository
                    serviceScope.launch {
                        runCatching { repo.addClip(text) }
                            .onFailure { Log.e(TAG, "Failed adding clipboard clip", it) }
                    }
                }
            }
        }.onFailure {
            Log.w(TAG, "Ignored clipboard read failure", it)
        }
    }

    private val inputBridge = object : KeyboardInputBridge {
        override val imeAction: Int get() = currentImeAction

        override fun commitChar(text: String) {
            handleCommitText(text)
        }

        override fun commitEmoji(emoji: String) {
            val ic = currentInputConnection ?: return
            runCatching { ic.commitText(emoji, 1) }
                .onFailure { Log.w(TAG, "commitEmoji failed", it) }
            val repo = (application as KlavishaApp).container.settingsRepository
            serviceScope.launch {
                runCatching { repo.recordRecentEmoji(emoji) }
            }
            refreshInputContext()
        }

        override fun commitSuggestion(suggestion: PredictionSuggestion) {
            handleCommitSuggestion(suggestion)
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
            runCatching {
                if (::clipboardManager.isInitialized) {
                    val clip = ClipData.newPlainText("Клавиша", text)
                    clipboardManager.setPrimaryClip(clip)
                }
            }.onFailure {
                Log.w(TAG, "Failed setting primary clip", it)
            }
            val repo = (application as KlavishaApp).container.clipboardRepository
            serviceScope.launch {
                runCatching { repo.addClip(text) }
            }
        }

        override fun hideKeyboard() {
            runCatching { requestHideSelf(0) }
                .onFailure { Log.w(TAG, "requestHideSelf failed", it) }
        }

        override fun getRawKeyEventMeta(): Int = buildMetaState()
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { savedStateController.performRestore(null) }
        moveLifecycleTo(Lifecycle.State.CREATED)
        runCatching {
            clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboardManager.addPrimaryClipChangedListener(clipListener)
        }.onFailure {
            Log.e(TAG, "ClipboardManager init failed", it)
        }
        val app = application as KlavishaApp
        serviceScope.launch {
            app.container.settingsRepository.settings.collect { settings ->
                currentSettingsSnapshot = settings
                app.container.predictionEngine.requestPredictions(inputContextSnapshot, settings)
            }
        }
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        runCatching {
            if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
                lifecycleRegistry.currentState = target
            }
        }.onFailure {
            Log.w(TAG, "Lifecycle transition to $target failed", it)
        }
    }

    private fun attachViewTreeOwners() {
        runCatching {
            val decorView = window?.window?.decorView ?: return
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }.onFailure {
            Log.w(TAG, "attachViewTreeOwners failed", it)
        }
    }

    private fun showSafeToast(msg: String) {
        runCatching {
            Toast.makeText(this@KlavishaInputMethodService, msg, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Log.w(TAG, "Toast failed: $msg", it)
        }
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
                val predictionState by app.container.predictionEngine.uiState.collectAsState()
                val dictWords by app.container.predictionRepository.allWords.collectAsState(initial = emptyList())
                val dictBigrams by app.container.predictionRepository.allBigrams.collectAsState(initial = emptyList())

                KeyboardRoot(
                    settings = settings,
                    modifiers = modifierState,
                    clipboardItems = clipboardItems,
                    bridge = inputBridge,
                    feedbackEngine = app.container.feedbackEngine,
                    onUpdateModifiers = { modifierState = it },
                    onUpdateSettings = { updater ->
                        serviceScope.launch {
                            runCatching { app.container.settingsRepository.update(updater) }
                        }
                    },
                    onAddClip = { text ->
                        serviceScope.launch { runCatching { app.container.clipboardRepository.addClip(text) } }
                    },
                    onTogglePinClip = { item ->
                        serviceScope.launch { runCatching { app.container.clipboardRepository.togglePin(item) } }
                    },
                    onDeleteClip = { id ->
                        serviceScope.launch { runCatching { app.container.clipboardRepository.deleteById(id) } }
                    },
                    onClearUnpinnedClips = {
                        serviceScope.launch { runCatching { app.container.clipboardRepository.clearUnpinned() } }
                    },
                    onShowToast = { msg -> showSafeToast(msg) },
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
                    inputContext = inputContextSnapshot,
                    predictionState = predictionState,
                    onClearLearnedData = {
                        app.container.predictionEngine.clearLearnedData()
                    },
                    dictionaryWords = dictWords,
                    dictionaryBigrams = dictBigrams,
                    onSaveDictWord = { word, lang, freq, origNorm, origLang ->
                        serviceScope.launch {
                            app.container.predictionRepository.saveWord(word, lang, freq, origNorm, origLang)
                        }
                    },
                    onDeleteDictWord = { norm, lang ->
                        serviceScope.launch {
                            app.container.predictionRepository.deleteWord(norm, lang)
                        }
                    },
                    onSaveDictBigram = { prev, next, lang, freq, orig ->
                        serviceScope.launch {
                            app.container.predictionRepository.saveBigram(prev, next, lang, freq, orig)
                        }
                    },
                    onDeleteDictBigram = { prev, next, lang ->
                        serviceScope.launch {
                            app.container.predictionRepository.deleteBigram(prev, next, lang)
                        }
                    },
                    onClearDictByLang = { lang ->
                        serviceScope.launch {
                            app.container.predictionRepository.clearByLang(lang)
                        }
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
        moveLifecycleTo(Lifecycle.State.RESUMED)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            moveLifecycleTo(Lifecycle.State.CREATED)
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        attachViewTreeOwners()
        moveLifecycleTo(Lifecycle.State.RESUMED)
        currentImeAction = imeActionFromEditorInfo(info)
        isPasswordField = isPasswordInputType(info)
        refreshInputContext()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        refreshInputContext()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        showUnicodeDialog = false
        unicodeTargetSlot = null
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            moveLifecycleTo(Lifecycle.State.CREATED)
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        runCatching {
            if (::clipboardManager.isInitialized) {
                clipboardManager.removePrimaryClipChangedListener(clipListener)
            }
        }
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        runCatching { store.clear() }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshInputContext() {
        val before = if (isPasswordField) {
            ""
        } else {
            safeGetTextBeforeCursor(currentInputConnection, 180)
        }
        val snapshot = parseInputContext(before, isPasswordField)
        inputContextSnapshot = snapshot
        val app = application as KlavishaApp
        app.container.predictionEngine.requestPredictions(snapshot, currentSettingsSnapshot)
    }

    private fun handleCommitSuggestion(suggestion: PredictionSuggestion) {
        val ic = currentInputConnection ?: return
        val app = application as KlavishaApp
        val prevSnapshot = inputContextSnapshot
        runCatching {
            if (suggestion.kind == SuggestionKind.SENTENCE_AI) {
                val before = prevSnapshot.beforeCursor
                val needsSpace = before.isNotEmpty() && !before.last().isWhitespace()
                val text = if (needsSpace) " ${suggestion.text} " else "${suggestion.text} "
                ic.commitText(text, 1)
            } else {
                val activeLen = prevSnapshot.activeWord.length
                if (activeLen > 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val cpCount = prevSnapshot.activeWord.codePointCount(0, prevSnapshot.activeWord.length)
                        ic.deleteSurroundingTextInCodePoints(cpCount, 0)
                    } else {
                        ic.deleteSurroundingText(activeLen, 0)
                    }
                }
                ic.commitText("${suggestion.text} ", 1)
            }
        }.onFailure {
            Log.w(TAG, "commitSuggestion failed", it)
        }
        app.container.predictionEngine.learnSelectedSuggestion(
            suggestion = suggestion,
            previousWord = prevSnapshot.previousWord,
            settings = currentSettingsSnapshot,
            isPasswordField = isPasswordField
        )
        clearOneShotModifiers()
        refreshInputContext()
    }

    private fun safeGetTextBeforeCursor(ic: InputConnection?, length: Int): String =
        runCatching { ic?.getTextBeforeCursor(length, 0)?.toString().orEmpty() }.getOrDefault("")

    private fun safeGetTextAfterCursor(ic: InputConnection?, length: Int): String =
        runCatching { ic?.getTextAfterCursor(length, 0)?.toString().orEmpty() }.getOrDefault("")

    private fun safeGetSelectedText(ic: InputConnection?): CharSequence? =
        runCatching { ic?.getSelectedText(0) }.getOrNull()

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
        val prevSnapshot = inputContextSnapshot
        runCatching {
            val selected = safeGetSelectedText(ic)
            if (modifierState.insertOvr && selected.isNullOrEmpty() && text.isNotEmpty()) {
                val after = safeGetTextAfterCursor(ic, 2)
                if (after.isNotEmpty() && after[0] != '\n') {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        ic.deleteSurroundingTextInCodePoints(0, 1)
                    } else {
                        ic.deleteSurroundingText(0, 1)
                    }
                }
            }
            ic.commitText(text, 1)
        }.onFailure {
            Log.w(TAG, "commitText failed", it)
        }

        if (text.length == 1 && (text[0].isWhitespace() || text[0] in ".,!?;:")) {
            val completedWord = prevSnapshot.activeWord
            if (completedWord.isNotEmpty()) {
                (application as KlavishaApp).container.predictionEngine.learnCommittedWord(
                    word = completedWord,
                    previousWord = prevSnapshot.previousWord,
                    settings = currentSettingsSnapshot,
                    isPasswordField = isPasswordField
                )
            }
        }

        clearOneShotModifiers()
        refreshInputContext()
    }

    private fun handleAction(action: KeyboardAction) {
        val ic = currentInputConnection ?: return
        val meta = buildMetaState()
        val prevSnapshot = inputContextSnapshot
        runCatching {
            when (action) {
                KeyboardAction.BACKSPACE -> {
                    if (modifierState.ctrl) {
                        deletePreviousWord()
                    } else {
                        val selected = safeGetSelectedText(ic)
                        if (!selected.isNullOrEmpty()) {
                            ic.commitText("", 1)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            val before = safeGetTextBeforeCursor(ic, 4)
                            if (before.isNotEmpty()) {
                                ic.deleteSurroundingTextInCodePoints(1, 0)
                            } else {
                                sendKey(KeyEvent.KEYCODE_DEL, meta)
                            }
                        } else {
                            sendKey(KeyEvent.KEYCODE_DEL, meta)
                        }
                    }
                }
                KeyboardAction.DELETE -> {
                    val selected = safeGetSelectedText(ic)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText("", 1)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        ic.deleteSurroundingTextInCodePoints(0, 1)
                    } else {
                        sendKey(KeyEvent.KEYCODE_FORWARD_DEL, meta)
                    }
                }
                KeyboardAction.TAB -> sendKey(KeyEvent.KEYCODE_TAB, meta)
                KeyboardAction.ENTER -> {
                    if (prevSnapshot.activeWord.isNotEmpty()) {
                        (application as KlavishaApp).container.predictionEngine.learnCommittedWord(
                            word = prevSnapshot.activeWord,
                            previousWord = prevSnapshot.previousWord,
                            settings = currentSettingsSnapshot,
                            isPasswordField = isPasswordField
                        )
                    }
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
                }
                KeyboardAction.SPACE -> {
                    if (modifierState.ctrl || modifierState.alt || modifierState.meta) {
                        sendKey(KeyEvent.KEYCODE_SPACE, meta)
                    } else {
                        handleCommitText(" ")
                        return
                    }
                }
                KeyboardAction.ESC -> sendKey(KeyEvent.KEYCODE_ESCAPE, meta)
                KeyboardAction.DELETE_WORD -> deletePreviousWord()
                KeyboardAction.DELETE_LINE -> deleteCurrentLine()
                KeyboardAction.COPY -> {
                    ic.performContextMenuAction(android.R.id.copy)
                    sendKey(KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
                }
                KeyboardAction.CUT -> ic.performContextMenuAction(android.R.id.cut)
                KeyboardAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
                KeyboardAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
                KeyboardAction.UNDO -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        ic.performContextMenuAction(android.R.id.undo)
                    } else {
                        sendKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
                    }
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
                }
                KeyboardAction.ARROW_UP -> sendKey(KeyEvent.KEYCODE_DPAD_UP, meta)
                KeyboardAction.ARROW_DOWN -> sendKey(KeyEvent.KEYCODE_DPAD_DOWN, meta)
                KeyboardAction.ARROW_LEFT -> sendKey(KeyEvent.KEYCODE_DPAD_LEFT, meta)
                KeyboardAction.ARROW_RIGHT -> sendKey(KeyEvent.KEYCODE_DPAD_RIGHT, meta)
                KeyboardAction.HOME -> sendKey(KeyEvent.KEYCODE_MOVE_HOME, meta)
                KeyboardAction.END -> sendKey(KeyEvent.KEYCODE_MOVE_END, meta)
                KeyboardAction.PAGE_UP -> sendKey(KeyEvent.KEYCODE_PAGE_UP, meta)
                KeyboardAction.PAGE_DOWN -> sendKey(KeyEvent.KEYCODE_PAGE_DOWN, meta)
                KeyboardAction.PRTSC -> sendKey(KeyEvent.KEYCODE_SYSRQ, meta)
                KeyboardAction.SCRLK -> {
                    modifierState = modifierState.copy(scrLock = !modifierState.scrLock)
                    sendKey(KeyEvent.KEYCODE_SCROLL_LOCK, meta)
                    return
                }
                KeyboardAction.PAUSE -> sendKey(KeyEvent.KEYCODE_BREAK, meta)
                KeyboardAction.MENU -> sendKey(KeyEvent.KEYCODE_MENU, meta)
                KeyboardAction.NUMLK -> {
                    modifierState = modifierState.copy(numLock = !modifierState.numLock)
                    sendKey(KeyEvent.KEYCODE_NUM_LOCK, meta)
                    return
                }
                KeyboardAction.FNLK -> {
                    modifierState = modifierState.copy(fnLock = !modifierState.fnLock)
                    return
                }
                KeyboardAction.INS -> {
                    modifierState = modifierState.copy(insertOvr = !modifierState.insertOvr)
                    sendKey(KeyEvent.KEYCODE_INSERT, meta)
                    return
                }
            }
        }.onFailure {
            Log.w(TAG, "handleAction($action) failed", it)
        }
        clearOneShotModifiers()
        refreshInputContext()
    }

    private fun deletePreviousWord() {
        val ic = currentInputConnection ?: return
        val before = safeGetTextBeforeCursor(ic, 80)
        if (before.isEmpty()) {
            sendKey(KeyEvent.KEYCODE_DEL, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
            return
        }
        var end = before.length
        while (end > 0 && before[end - 1].isWhitespace()) end--
        while (end > 0 && !before[end - 1].isWhitespace()) end--
        val slice = before.substring(end)
        if (slice.isNotEmpty()) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val cpCount = slice.codePointCount(0, slice.length)
                    ic.deleteSurroundingTextInCodePoints(cpCount, 0)
                } else {
                    ic.deleteSurroundingText(slice.length, 0)
                }
            }.onFailure {
                Log.w(TAG, "deletePreviousWord failed", it)
            }
        }
    }

    private fun deleteCurrentLine() {
        val ic = currentInputConnection ?: return
        runCatching {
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
            val before = safeGetTextBeforeCursor(ic, 200)
            val after = safeGetTextAfterCursor(ic, 200)
            val delBefore = before.substringAfterLast('\n', before).length
            val delAfter = after.substringBefore('\n', after).length
            ic.deleteSurroundingText(delBefore, delAfter)
        }.onFailure {
            Log.w(TAG, "deleteCurrentLine failed", it)
        }
    }

    private fun sendKey(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        runCatching {
            val now = SystemClock.uptimeMillis()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
        }.onFailure {
            Log.w(TAG, "sendKey($keyCode) failed", it)
        }
    }

    companion object {
        private const val TAG = "KlavishaIME"
    }
}
