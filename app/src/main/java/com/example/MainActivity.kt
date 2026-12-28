package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ai.configureAppCheck
import com.example.data.BuiltInThemes
import com.example.data.EditorMetrics
import com.example.data.KeyboardTab
import com.example.data.ModifierState
import com.example.data.PredictionSuggestion
import com.example.data.SuggestionKind
import com.example.ime.KeyboardAction
import com.example.ime.KeyboardInputBridge
import com.example.ime.KlavishaInputMethodService
import com.example.ime.parseInputContext
import com.example.ui.keyboard.DictionaryEditorOverlay
import com.example.ui.keyboard.KeyboardRoot
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val app = application as KlavishaApp
            val settings by app.container.settingsRepository.settings.collectAsState(
                initial = com.example.data.KeyboardSettings()
            )
            val isSysDark = isSystemInDarkTheme()
            val useDark = when (settings.themeMode) {
                com.example.data.ThemeMode.SYSTEM -> isSysDark
                com.example.data.ThemeMode.LIGHT -> false
                com.example.data.ThemeMode.DARK -> true
            }
            MyApplicationTheme(darkTheme = useDark) {
                CompanionHomeScreen(app = app)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanionHomeScreen(app: KlavishaApp) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val clipboardManager = remember {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    val settings by app.container.settingsRepository.settings.collectAsState(
        initial = com.example.data.KeyboardSettings()
    )
    val clipboardItems by app.container.clipboardRepository.items.collectAsState(initial = emptyList())
    val predictionState by app.container.predictionEngine.uiState.collectAsState()
    val dictWords by app.container.predictionRepository.allWords.collectAsState(initial = emptyList())
    val dictBigrams by app.container.predictionRepository.allBigrams.collectAsState(initial = emptyList())

    val keyboardController = LocalSoftwareKeyboardController.current
    val hostView = LocalView.current
    val testFieldFocusRequester = remember { FocusRequester() }

    var isImeRegistered by remember { mutableStateOf(checkImeRegistered(context)) }
    var isImeEnabled by remember { mutableStateOf(checkImeEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(checkImeSelected(context)) }
    var showPreviewKeyboard by remember { mutableStateOf(false) }
    var showUnicodeDialog by remember { mutableStateOf(false) }
    var showDictDialog by remember { mutableStateOf(false) }
    var unicodeTargetSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var testValue by remember { mutableStateOf(TextFieldValue("Привет! Проверьте раскладки, F1–F12 и Unicode ✨")) }
    var modifiers by remember { mutableStateOf(ModifierState()) }
    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }
    var lastEventNote by remember { mutableStateOf<String?>(null) }

    val refreshImeStatus = remember(context) {
        {
            isImeRegistered = checkImeRegistered(context)
            isImeEnabled = checkImeEnabled(context)
            isImeSelected = checkImeSelected(context)
        }
    }

    // Real-time refresh on both ON_RESUME and Settings.Secure changes (updates instantly after system picker)
    DisposableEffect(lifecycleOwner, context) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshImeStatus()
            }
        }
        val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        val resolver = context.contentResolver
        runCatching {
            resolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS),
                false,
                settingsObserver
            )
            resolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD),
                false,
                settingsObserver
            )
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching { resolver.unregisterContentObserver(settingsObserver) }
        }
    }

    val metrics by remember(testValue) {
        derivedStateOf { computeEditorMetrics(testValue) }
    }

    fun pushUndo(snapshot: TextFieldValue) {
        if (undoStack.lastOrNull()?.text != snapshot.text) {
            undoStack.add(snapshot)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    fun clearOneShotMods() {
        modifiers = modifiers.copy(ctrl = false, shift = false, alt = false, meta = false, altGr = false)
    }

    fun replaceRange(start: Int, end: Int, replacement: String) {
        pushUndo(testValue)
        val t = testValue.text
        val s = start.coerceIn(0, t.length)
        val e = end.coerceIn(s, t.length)
        val newText = t.substring(0, s) + replacement + t.substring(e)
        val newCursor = s + replacement.length
        testValue = TextFieldValue(newText, TextRange(newCursor))
    }

    val previewInputContext by remember(testValue) {
        derivedStateOf {
            val cursor = testValue.selection.end.coerceIn(0, testValue.text.length)
            parseInputContext(testValue.text.substring(0, cursor), isPasswordField = false)
        }
    }

    androidx.compose.runtime.LaunchedEffect(previewInputContext, settings, showPreviewKeyboard) {
        if (showPreviewKeyboard) {
            app.container.predictionEngine.requestPredictions(previewInputContext, settings)
        }
    }

    fun safeOffsetByCodePoints(text: String, index: Int, offset: Int): Int =
        runCatching { text.offsetByCodePoints(index.coerceIn(0, text.length), offset) }
            .getOrElse { (index + offset).coerceIn(0, text.length) }

    val currentSettings by androidx.compose.runtime.rememberUpdatedState(settings)

    val localBridge = remember {
        object : KeyboardInputBridge {
            override val imeAction: Int = EditorInfo.IME_ACTION_DONE

            override fun commitChar(text: String) {
                if (modifiers.ctrl && text.length == 1) {
                    when (text[0].lowercaseChar()) {
                        'a', 'ф' -> { performAction(KeyboardAction.SELECT_ALL); return }
                        'c', 'с' -> { performAction(KeyboardAction.COPY); return }
                        'x', 'ч' -> { performAction(KeyboardAction.CUT); return }
                        'v', 'м' -> { performAction(KeyboardAction.PASTE); return }
                        'z', 'я' -> { performAction(KeyboardAction.UNDO); return }
                        'y', 'н' -> { performAction(KeyboardAction.REDO); return }
                    }
                }
                if (modifiers.ctrl || modifiers.alt || modifiers.meta) {
                    lastEventNote = "Сочетание: ${modifiers.activeSummary()}+$text"
                    clearOneShotMods()
                    return
                }
                val sel = testValue.selection
                val s = sel.min.coerceIn(0, testValue.text.length)
                var e = sel.max.coerceIn(s, testValue.text.length)
                if (modifiers.insertOvr && s == e && e < testValue.text.length && testValue.text[e] != '\n') {
                    val cpLen = runCatching { Character.charCount(testValue.text.codePointAt(e)) }.getOrDefault(1)
                    e = (e + cpLen).coerceAtMost(testValue.text.length)
                }
                if (text.length == 1 && (text[0].isWhitespace() || text[0] in ".,!?;:")) {
                    val ctx = parseInputContext(testValue.text.substring(0, s), false)
                    if (ctx.activeWord.isNotEmpty()) {
                        app.container.predictionEngine.learnCommittedWord(
                            word = ctx.activeWord,
                            previousWord = ctx.previousWord,
                            settings = currentSettings,
                            isPasswordField = false
                        )
                    }
                }
                replaceRange(s, e, text)
                clearOneShotMods()
            }

            override fun commitEmoji(emoji: String) {
                val sel = testValue.selection
                replaceRange(sel.min, sel.max, emoji)
                scope.launch { app.container.settingsRepository.recordRecentEmoji(emoji) }
            }

            override fun commitSuggestion(suggestion: PredictionSuggestion) {
                val t = testValue.text
                val s = testValue.selection.min.coerceIn(0, t.length)
                val e = testValue.selection.max.coerceIn(s, t.length)
                val ctx = parseInputContext(t.substring(0, s), false)
                if (suggestion.kind == SuggestionKind.SENTENCE_AI) {
                    val needsSpace = ctx.beforeCursor.isNotEmpty() && !ctx.beforeCursor.last().isWhitespace()
                    replaceRange(s, e, if (needsSpace) " ${suggestion.text} " else "${suggestion.text} ")
                } else {
                    val start = (s - ctx.activeWord.length).coerceAtLeast(0)
                    replaceRange(start, e, "${suggestion.text} ")
                }
                app.container.predictionEngine.learnSelectedSuggestion(
                    suggestion = suggestion,
                    previousWord = ctx.previousWord,
                    settings = currentSettings,
                    isPasswordField = false
                )
                clearOneShotMods()
            }

            override fun performAction(action: KeyboardAction) {
                val t = testValue.text
                val s = testValue.selection.min.coerceIn(0, t.length)
                val e = testValue.selection.max.coerceIn(s, t.length)
                when (action) {
                    KeyboardAction.BACKSPACE -> {
                        if (modifiers.ctrl) {
                            performAction(KeyboardAction.DELETE_WORD)
                            return
                        }
                        if (s != e) {
                            replaceRange(s, e, "")
                        } else if (s > 0) {
                            val cpStart = safeOffsetByCodePoints(t, s, -1)
                            replaceRange(cpStart, s, "")
                        }
                    }
                    KeyboardAction.DELETE -> {
                        if (s != e) {
                            replaceRange(s, e, "")
                        } else if (e < t.length) {
                            val cpEnd = safeOffsetByCodePoints(t, e, 1)
                            replaceRange(e, cpEnd, "")
                        }
                    }
                    KeyboardAction.DELETE_WORD -> {
                        var end = s
                        while (end > 0 && t[end - 1].isWhitespace()) end--
                        while (end > 0 && !t[end - 1].isWhitespace()) end--
                        replaceRange(end, e, "")
                    }
                    KeyboardAction.DELETE_LINE -> {
                        val lineStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                        val lineEnd = t.indexOf('\n', e).let { if (it < 0) t.length else it + 1 }
                        replaceRange(lineStart, lineEnd, "")
                    }
                    KeyboardAction.TAB -> replaceRange(s, e, "\t")
                    KeyboardAction.ENTER -> replaceRange(s, e, "\n")
                    KeyboardAction.SPACE -> replaceRange(s, e, " ")
                    KeyboardAction.SELECT_ALL -> {
                        testValue = testValue.copy(selection = TextRange(0, t.length))
                    }
                    KeyboardAction.COPY -> {
                        val copied = if (s != e) t.substring(s, e) else t
                        if (copied.isNotEmpty()) {
                            copyToSystemClipboard(copied)
                            Toast.makeText(context, "Скопировано в буфер", Toast.LENGTH_SHORT).show()
                        }
                    }
                    KeyboardAction.CUT -> {
                        if (s != e) {
                            copyToSystemClipboard(t.substring(s, e))
                            replaceRange(s, e, "")
                        }
                    }
                    KeyboardAction.PASTE -> {
                        val clipText = runCatching {
                            clipboardManager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                        }.getOrNull()
                        if (!clipText.isNullOrEmpty()) replaceRange(s, e, clipText)
                    }
                    KeyboardAction.UNDO -> {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(testValue)
                            testValue = undoStack.removeAt(undoStack.lastIndex)
                        }
                    }
                    KeyboardAction.REDO -> {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(testValue)
                            testValue = redoStack.removeAt(redoStack.lastIndex)
                        }
                    }
                    KeyboardAction.ARROW_LEFT -> {
                        val pos = if (s > 0) safeOffsetByCodePoints(t, s, -1) else 0
                        testValue = testValue.copy(selection = TextRange(pos))
                    }
                    KeyboardAction.ARROW_RIGHT -> {
                        val pos = if (e < t.length) safeOffsetByCodePoints(t, e, 1) else t.length
                        testValue = testValue.copy(selection = TextRange(pos))
                    }
                    KeyboardAction.ARROW_UP -> {
                        val lineStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                        if (lineStart > 0) {
                            val col = s - lineStart
                            val prevEnd = lineStart - 1
                            val prevStart = t.lastIndexOf('\n', (prevEnd - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                            val target = (prevStart + col).coerceAtMost(prevEnd)
                            testValue = testValue.copy(selection = TextRange(target))
                        } else {
                            testValue = testValue.copy(selection = TextRange(0))
                        }
                    }
                    KeyboardAction.ARROW_DOWN -> {
                        val lineStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                        val col = s - lineStart
                        val lineEnd = t.indexOf('\n', s)
                        if (lineEnd >= 0) {
                            val nextStart = lineEnd + 1
                            val nextEnd = t.indexOf('\n', nextStart).let { if (it < 0) t.length else it }
                            val target = (nextStart + col).coerceAtMost(nextEnd)
                            testValue = testValue.copy(selection = TextRange(target))
                        } else {
                            testValue = testValue.copy(selection = TextRange(t.length))
                        }
                    }
                    KeyboardAction.HOME -> {
                        val pos = if (modifiers.ctrl) 0 else {
                            t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                        }
                        testValue = testValue.copy(selection = TextRange(pos))
                    }
                    KeyboardAction.END -> {
                        val pos = if (modifiers.ctrl) t.length else {
                            t.indexOf('\n', e).let { if (it < 0) t.length else it }
                        }
                        testValue = testValue.copy(selection = TextRange(pos))
                    }
                    KeyboardAction.INS -> modifiers = modifiers.copy(insertOvr = !modifiers.insertOvr)
                    KeyboardAction.NUMLK -> modifiers = modifiers.copy(numLock = !modifiers.numLock)
                    KeyboardAction.SCRLK -> modifiers = modifiers.copy(scrLock = !modifiers.scrLock)
                    KeyboardAction.FNLK -> modifiers = modifiers.copy(fnLock = !modifiers.fnLock)
                    KeyboardAction.ESC,
                    KeyboardAction.PAGE_UP,
                    KeyboardAction.PAGE_DOWN,
                    KeyboardAction.PRTSC,
                    KeyboardAction.PAUSE,
                    KeyboardAction.MENU -> {
                        lastEventNote = "Отправлено: ${action.name}"
                    }
                }
                clearOneShotMods()
            }

            override fun sendFunctionKey(number: Int) {
                lastEventNote = "Функциональная клавиша: F$number (${modifiers.activeSummary()})"
                clearOneShotMods()
            }

            override fun copyToSystemClipboard(text: String) {
                runCatching { clipboardManager.setPrimaryClip(ClipData.newPlainText("Клавиша", text)) }
                scope.launch { runCatching { app.container.clipboardRepository.addClip(text) } }
            }

            override fun hideKeyboard() {
                showPreviewKeyboard = false
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E2A78), Color(0xFF3949AB), Color(0xFF0284C7))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_klavisha_icon_1798348874617),
                            contentDescription = "Иконка приложения Клавиша",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.main_hero_title),
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.main_hero_subtitle),
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Step-by-step system IME setup card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Service registration badge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isImeRegistered) Color(0xFF16A34A).copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isImeRegistered) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isImeRegistered) Color(0xFF16A34A) else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isImeRegistered) stringResource(R.string.main_ime_registered)
                                    else stringResource(R.string.main_ime_not_registered),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isImeRegistered) Color(0xFF16A34A) else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = ComponentName(context, KlavishaInputMethodService::class.java).flattenToShortString(),
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SetupStepRow(
                            title = stringResource(R.string.main_step_enable_title),
                            description = stringResource(R.string.main_step_enable_desc),
                            active = isImeEnabled,
                            statusText = if (isImeEnabled) stringResource(R.string.main_status_enabled) else stringResource(R.string.main_status_disabled)
                        )
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }.isSuccess
                                if (!opened) {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_ime_settings_btn")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.main_step_enable_button))
                        }

                        SetupStepRow(
                            title = stringResource(R.string.main_step_select_title),
                            description = stringResource(R.string.main_step_select_desc),
                            active = isImeSelected,
                            statusText = if (isImeSelected) stringResource(R.string.main_status_selected) else stringResource(R.string.main_status_not_selected)
                        )
                        OutlinedButton(
                            onClick = {
                                refreshImeStatus()
                                if (!isImeEnabled) {
                                    Toast.makeText(context, "Сначала включите «Клавиша» на шаге 1", Toast.LENGTH_SHORT).show()
                                }
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                runCatching { imm?.showInputMethodPicker() }
                                    .onFailure { Toast.makeText(context, "Не удалось открыть выбор клавиатуры", Toast.LENGTH_SHORT).show() }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_ime_btn")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.main_step_select_button))
                        }

                        SetupStepRow(
                            title = stringResource(R.string.main_step_test_title),
                            description = stringResource(R.string.main_step_test_desc),
                            active = isImeEnabled && isImeSelected,
                            statusText = if (isImeSelected) "Готово" else "Шаг 3"
                        )
                        OutlinedButton(
                            onClick = {
                                showPreviewKeyboard = false
                                runCatching { testFieldFocusRequester.requestFocus() }
                                runCatching { keyboardController?.show() }
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                hostView.postDelayed({
                                    runCatching { imm?.showSoftInput(hostView, InputMethodManager.SHOW_IMPLICIT) }
                                }, 120L)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_system_kb_btn")
                        ) {
                            Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.main_step_test_button))
                        }

                        if (!isImeEnabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.main_restricted_note),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_app_info_btn")
                                ) {
                                    Text(stringResource(R.string.main_open_app_info), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Interactive Test Editor + Live Metrics
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.main_test_title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (modifiers.insertOvr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (modifiers.insertOvr) "OVR" else "INS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (modifiers.insertOvr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = testValue,
                            onValueChange = {
                                pushUndo(testValue)
                                testValue = it
                            },
                            placeholder = { Text(stringResource(R.string.main_test_placeholder), fontSize = 13.sp) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(testFieldFocusRequester)
                                .testTag("test_editor_input")
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MetricPill("Стр ${metrics.line} · Кол ${metrics.column}")
                            MetricPill("Симв: ${metrics.charCount}")
                            MetricPill("Слов: ${metrics.wordCount}")
                            MetricPill("Выд: ${metrics.selectionLength}")
                            MetricPill("Мод: ${modifiers.activeSummary()}")
                        }

                        AnimatedVisibility(visible = lastEventNote != null) {
                            Text(
                                text = lastEventNote.orEmpty(),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showPreviewKeyboard = !showPreviewKeyboard },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_preview_kb_btn")
                            ) {
                                Icon(
                                    imageVector = if (showPreviewKeyboard) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (showPreviewKeyboard) "Скрыть клавиатуру" else "Показать клавиатуру", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showDictDialog = true },
                                modifier = Modifier.testTag("main_open_dict_btn")
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = "Редактор словаря", modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    showPreviewKeyboard = true
                                    scope.launch {
                                        app.container.settingsRepository.update { it.copy(activeTab = KeyboardTab.SETTINGS) }
                                    }
                                },
                                modifier = Modifier.testTag("quick_settings_btn")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Настройки", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Privacy note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.main_privacy_note),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live docked interactive keyboard preview (same exact KeyboardRoot as IME Service!)
            AnimatedVisibility(visible = showPreviewKeyboard) {
                KeyboardRoot(
                    settings = settings,
                    modifiers = modifiers,
                    clipboardItems = clipboardItems,
                    bridge = localBridge,
                    feedbackEngine = app.container.feedbackEngine,
                    onUpdateModifiers = { modifiers = it },
                    onUpdateSettings = { updater ->
                        scope.launch { app.container.settingsRepository.update(updater) }
                    },
                    onAddClip = { text ->
                        scope.launch { app.container.clipboardRepository.addClip(text) }
                    },
                    onTogglePinClip = { item ->
                        scope.launch { app.container.clipboardRepository.togglePin(item) }
                    },
                    onDeleteClip = { id ->
                        scope.launch { app.container.clipboardRepository.deleteById(id) }
                    },
                    onClearUnpinnedClips = {
                        scope.launch { app.container.clipboardRepository.clearUnpinned() }
                    },
                    onShowToast = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                    inputContext = previewInputContext,
                    predictionState = predictionState,
                    onClearLearnedData = {
                        app.container.predictionEngine.clearLearnedData()
                    },
                    dictionaryWords = dictWords,
                    dictionaryBigrams = dictBigrams,
                    onSaveDictWord = { word, lang, freq, origNorm, origLang ->
                        scope.launch {
                            app.container.predictionRepository.saveWord(word, lang, freq, origNorm, origLang)
                        }
                    },
                    onDeleteDictWord = { norm, lang ->
                        scope.launch {
                            app.container.predictionRepository.deleteWord(norm, lang)
                        }
                    },
                    onSaveDictBigram = { prev, next, lang, freq, orig ->
                        scope.launch {
                            app.container.predictionRepository.saveBigram(prev, next, lang, freq, orig)
                        }
                    },
                    onDeleteDictBigram = { prev, next, lang ->
                        scope.launch {
                            app.container.predictionRepository.deleteBigram(prev, next, lang)
                        }
                    },
                    onClearDictByLang = { lang ->
                        scope.launch {
                            app.container.predictionRepository.clearByLang(lang)
                        }
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        }
    }

    if (showDictDialog) {
        val isSysDark = isSystemInDarkTheme()
        val palette = remember(settings, isSysDark) {
            BuiltInThemes.resolve(settings, isSysDark)
        }
        Dialog(
            onDismissRequest = { showDictDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.chassisColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 24.dp)
                    .height(480.dp)
                    .border(1.dp, palette.borderColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
            ) {
                DictionaryEditorOverlay(
                    words = dictWords,
                    bigrams = dictBigrams,
                    enabledLanguages = settings.enabledLanguages,
                    defaultLangCode = settings.activeLanguageCode,
                    palette = palette,
                    onSaveWord = { word, lang, freq, origNorm, origLang ->
                        scope.launch {
                            app.container.predictionRepository.saveWord(word, lang, freq, origNorm, origLang)
                        }
                    },
                    onDeleteWord = { norm, lang ->
                        scope.launch {
                            app.container.predictionRepository.deleteWord(norm, lang)
                        }
                    },
                    onSaveBigram = { prev, next, lang, freq, orig ->
                        scope.launch {
                            app.container.predictionRepository.saveBigram(prev, next, lang, freq, orig)
                        }
                    },
                    onDeleteBigram = { prev, next, lang ->
                        scope.launch {
                            app.container.predictionRepository.deleteBigram(prev, next, lang)
                        }
                    },
                    onClearAll = {
                        app.container.predictionEngine.clearLearnedData()
                    },
                    onClearByLang = { lang ->
                        scope.launch {
                            app.container.predictionRepository.clearByLang(lang)
                        }
                    },
                    onShowToast = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showDictDialog = false },
                    compact = false
                )
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    title: String,
    description: String,
    active: Boolean,
    statusText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = statusText,
            tint = if (active) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = statusText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (active) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(description, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MetricPill(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private fun computeEditorMetrics(value: TextFieldValue): EditorMetrics {
    val text = value.text
    val cursor = value.selection.end.coerceIn(0, text.length)
    val beforeCursor = text.substring(0, cursor)
    val line = beforeCursor.count { it == '\n' } + 1
    val lastNl = beforeCursor.lastIndexOf('\n')
    val column = cursor - lastNl
    val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    val charCount = text.codePointCount(0, text.length)
    return EditorMetrics(
        line = line,
        column = column,
        charCount = charCount,
        wordCount = words,
        selectionLength = value.selection.length
    )
}

private fun checkImeRegistered(context: Context): Boolean = runCatching {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    val targetClass = KlavishaInputMethodService::class.java.name
    imm.inputMethodList.any {
        it.packageName == context.packageName && it.serviceName == targetClass
    }
}.getOrDefault(false)

private fun checkImeEnabled(context: Context): Boolean = runCatching {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val targetClass = KlavishaInputMethodService::class.java.name
    val inList = imm?.enabledInputMethodList?.any {
        it.packageName == context.packageName && it.serviceName == targetClass
    } == true
    if (inList) return true
    val enabledRaw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS).orEmpty()
    val cn = ComponentName(context, KlavishaInputMethodService::class.java)
    enabledRaw.contains(cn.flattenToShortString()) || enabledRaw.contains(cn.flattenToString())
}.getOrDefault(false)

private fun checkImeSelected(context: Context): Boolean = runCatching {
    val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        ?: return false
    val cn = ComponentName(context, KlavishaInputMethodService::class.java)
    defaultIme == cn.flattenToShortString() ||
        defaultIme == cn.flattenToString() ||
        defaultIme.startsWith("${context.packageName}/")
}.getOrDefault(false)
