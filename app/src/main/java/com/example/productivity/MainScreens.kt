package com.example.productivity

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

internal enum class AppDestination {
    MENU,
    HOME,
    GOALS,
    HISTORY,
    AI_COACH,
    LOAD_PLAN
}

private class GoalChatUiState(initialBackendUrl: String) {
    var backendUrl by mutableStateOf(initialBackendUrl)
    var accessToken by mutableStateOf("")
    var messages by mutableStateOf(emptyList<GoalChatMessage>())
    var input by mutableStateOf("")
    var pendingDraft by mutableStateOf<GoalChatDraft?>(null)
    var isSending by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var saveNotice by mutableStateOf<String?>(null)
    var showSettings by mutableStateOf(true)
}

private enum class HistoryPeriod(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

private val Panel = Color(0xFF1A1C20)
private val PanelHighlight = Color(0xFF22242A)
private val PrimaryText = Color(0xFFF4F2EE)
private val SecondaryText = Color(0xFF999BA5)
private val Accent = Color(0xFFC7F36B)
private val Lavender = Color(0xFFC6B8FF)
private val WarmAccent = Color(0xFFF1B885)
private val ErrorColor = Color(0xFFFFB4AB)

@Composable
internal fun MainMenu(
    storageError: String?,
    canContinue: Boolean,
    onStartNewPlan: () -> Unit,
    onContinuePlan: () -> Unit,
    onLoadPreviousPlan: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        val wideLayout = maxWidth >= 760.dp
        val intro: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier = modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "DAYFRAME",
                        color = Accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Make room\nfor what matters.",
                    color = PrimaryText,
                    fontSize = 42.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.6).sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A little structure goes a long way.",
                    color = SecondaryText,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
            }
        }

        if (wideLayout) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                intro(Modifier.weight(0.9f))
                MenuOptions(
                    modifier = Modifier.weight(1.1f),
                    onStartNewPlan = onStartNewPlan,
                    canContinue = canContinue,
                    onContinuePlan = onContinuePlan,
                    onLoadPreviousPlan = onLoadPreviousPlan
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                intro(Modifier)
                MenuOptions(
                    onStartNewPlan = onStartNewPlan,
                    canContinue = canContinue,
                    onContinuePlan = onContinuePlan,
                    onLoadPreviousPlan = onLoadPreviousPlan
                )
            }
        }

        if (storageError != null) {
            StorageErrorBanner(
                message = storageError,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun MenuOptions(
    modifier: Modifier = Modifier,
    onStartNewPlan: () -> Unit,
    canContinue: Boolean,
    onContinuePlan: () -> Unit,
    onLoadPreviousPlan: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "YOUR PLANS",
            color = SecondaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        MenuOption(
            number = "01",
            title = "Start New Plan",
            subtitle = "Turn a fresh idea into a clear next step",
            accent = Accent,
            highlighted = true,
            onClick = onStartNewPlan
        )
        MenuOption(
            number = "02",
            title = "Continue Existing Plan",
            subtitle = "Pick up right where you left off",
            accent = Lavender,
            enabled = canContinue,
            disabledSubtitle = "Save a plan first to enable this option",
            onClick = onContinuePlan
        )
        MenuOption(
            number = "03",
            title = "Load Previous Plan",
            subtitle = "Revisit a plan from your history",
            accent = WarmAccent,
            onClick = onLoadPreviousPlan
        )
        Text(
            text = "One step at a time.",
            color = SecondaryText,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
private fun MenuOption(
    number: String,
    title: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    disabledSubtitle: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (!enabled) Panel.copy(alpha = 0.55f)
        else if (highlighted) PanelHighlight else Panel
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (enabled) 0.13f else 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    number,
                    color = if (enabled) accent else SecondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = if (enabled) PrimaryText else SecondaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    disabledSubtitle ?: subtitle,
                    color = SecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "›",
                color = if (enabled) accent else SecondaryText,
                fontSize = 28.sp,
                lineHeight = 28.sp
            )
        }
    }
}

@Composable
internal fun MainScreens(
    plan: PlanSession?,
    savedPlans: List<SavedPlan>,
    storageError: String?,
    destination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
    onSaveGoal: (Goal) -> Unit,
    onUpdateStatus: (Goal, GoalStatus) -> Unit,
    onToggleStep: (Goal, String) -> Unit,
    onSavePlan: (String) -> Boolean,
    onClosePlan: () -> Unit,
    onLoadPlan: (String) -> Unit,
    onReturnToMenu: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val aiPreferences = remember(context) {
        context.getSharedPreferences("ai_chat_settings", android.content.Context.MODE_PRIVATE)
    }
    val aiChatState = remember(aiPreferences) {
        GoalChatUiState(
            aiPreferences.getString("backend_url", DEFAULT_GOAL_CHAT_BACKEND_URL)
                ?: DEFAULT_GOAL_CHAT_BACKEND_URL
        )
    }
    var editingGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingGoal by rememberSaveable { mutableStateOf(false) }
    var showClosePrompt by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var closeAfterSave by rememberSaveable { mutableStateOf(false) }
    var planName by rememberSaveable { mutableStateOf("") }
    val goals = plan?.goals.orEmpty()
    val editingGoal = goals.firstOrNull { it.id == editingGoalId }

    fun requestSavePlan(closeAfter: Boolean) {
        planName = plan?.name?.ifBlank { "My Plan" } ?: "My Plan"
        closeAfterSave = closeAfter
        showSaveDialog = true
    }

    fun requestClosePlan() {
        if (plan?.hasUnsavedChanges == true) {
            showClosePrompt = true
        } else {
            onClosePlan()
        }
    }

    if (showClosePrompt) {
        AlertDialog(
            onDismissRequest = { showClosePrompt = false },
            title = { Text("Unsaved plan changes") },
            text = { Text("Would you like to save your changes before closing this plan?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClosePrompt = false
                        requestSavePlan(closeAfter = true)
                    }
                ) {
                    Text("Save Plan", color = Accent)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showClosePrompt = false
                            onClosePlan()
                        }
                    ) {
                        Text("Discard", color = WarmAccent)
                    }
                    TextButton(onClick = { showClosePrompt = false }) {
                        Text("Cancel", color = SecondaryText)
                    }
                }
            },
            containerColor = Panel,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                closeAfterSave = false
            },
            title = { Text("Save Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose a name for this saved plan.", color = SecondaryText)
                    OutlinedTextField(
                        value = planName,
                        onValueChange = { planName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Plan name") },
                        singleLine = true,
                        colors = inputColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = planName.isNotBlank() && storageError == null,
                    onClick = {
                        if (onSavePlan(planName.trim())) {
                            showSaveDialog = false
                            if (closeAfterSave) {
                                closeAfterSave = false
                                onClosePlan()
                            }
                        }
                    }
                ) {
                    Text("Save", color = Accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSaveDialog = false
                        closeAfterSave = false
                    }
                ) {
                    Text("Cancel", color = SecondaryText)
                }
            },
            containerColor = Panel,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }

    Scaffold(
        containerColor = Canvas,
        contentWindowInsets = if (plan != null) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        } else {
            WindowInsets.safeDrawing
        },
        bottomBar = {
            if (plan != null) {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(
                        selected = destination == AppDestination.HOME,
                        onClick = { onDestinationChange(AppDestination.HOME) },
                        icon = { Text("⌂", fontSize = 20.sp) },
                        label = { Text("Home") },
                        colors = navigationColors()
                    )
                    NavigationBarItem(
                        selected = destination == AppDestination.GOALS,
                        onClick = { onDestinationChange(AppDestination.GOALS) },
                        icon = { Text("◎", fontSize = 20.sp) },
                        label = { Text("Goal") },
                        colors = navigationColors()
                    )
                    NavigationBarItem(
                        selected = destination == AppDestination.HISTORY,
                        onClick = { onDestinationChange(AppDestination.HISTORY) },
                        icon = { Text("↺", fontSize = 20.sp) },
                        label = { Text("History") },
                        colors = navigationColors()
                    )
                    NavigationBarItem(
                        selected = destination == AppDestination.AI_COACH,
                        onClick = { onDestinationChange(AppDestination.AI_COACH) },
                        icon = { Text("✦", fontSize = 20.sp) },
                        label = { Text("AI Coach") },
                        colors = navigationColors()
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val wideLayout = maxWidth >= 760.dp
            val horizontalPadding = if (wideLayout) 40.dp else 22.dp
            val contentModifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 24.dp)
                .verticalScroll(rememberScrollState())

            Column(contentModifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                if (storageError != null) {
                    StorageErrorBanner(storageError)
                }
                when (destination) {
                    AppDestination.HOME -> if (plan != null) {
                        HomeScreen(
                            plan = plan,
                            onUpdateStatus = onUpdateStatus,
                            onOpenGoals = { onDestinationChange(AppDestination.GOALS) },
                            onSavePlan = { requestSavePlan(closeAfter = false) },
                            onClosePlan = ::requestClosePlan,
                            canEdit = storageError == null
                        )
                    }

                    AppDestination.GOALS -> {
                        if (plan != null && (creatingGoal || editingGoalId != null)) {
                            GoalEditor(
                                goal = editingGoal,
                                onCancel = {
                                    creatingGoal = false
                                    editingGoalId = null
                                },
                                onSave = { updatedGoal ->
                                    onSaveGoal(updatedGoal)
                                    creatingGoal = false
                                    editingGoalId = null
                                }
                            )
                        } else {
                            GoalScreen(
                                goals = goals,
                                onCreateGoal = { creatingGoal = true },
                                onEditGoal = { editingGoalId = it.id },
                                onToggleStep = { goal, stepId -> onToggleStep(goal, stepId) },
                                canEdit = storageError == null
                            )
                        }
                    }

                    AppDestination.HISTORY -> GoalHistoryScreen(goals = goals)
                    AppDestination.AI_COACH -> AiGoalChatScreen(
                        state = aiChatState,
                        onBackendUrlChange = { url ->
                            aiChatState.backendUrl = url
                            aiPreferences.edit().putString("backend_url", url).apply()
                        },
                        onSaveGoal = onSaveGoal
                    )
                    AppDestination.LOAD_PLAN -> SavedPlanListScreen(
                        plans = savedPlans,
                        storageError = storageError,
                        onLoad = onLoadPlan,
                        onBack = onReturnToMenu
                    )
                    AppDestination.MENU -> Unit
                }
            }
        }
    }
}

@Composable
private fun AiGoalChatScreen(
    state: GoalChatUiState,
    onBackendUrlChange: (String) -> Unit,
    onSaveGoal: (Goal) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    PageHeader(
        eyebrow = "AI GOAL COACH",
        title = "Talk it through",
        subtitle = "Describe what you want to achieve. I can help shape it into a goal and practical steps."
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Panel,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            "Chat is sent to your configured backend and model provider. A goal is only added after you review and confirm it.",
            modifier = Modifier.padding(14.dp),
            color = SecondaryText,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }

    if (state.showSettings) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FormLabel("Connection Settings")
            OutlinedTextField(
                value = state.backendUrl,
                onValueChange = onBackendUrlChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Backend URL") },
                placeholder = { Text(DEFAULT_GOAL_CHAT_BACKEND_URL) },
                singleLine = true,
                colors = inputColors()
            )
            OutlinedTextField(
                value = state.accessToken,
                onValueChange = { state.accessToken = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Backend access token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = inputColors()
            )
            Text(
                "The access token is kept in memory only and is cleared when you close the app.",
                color = SecondaryText,
                fontSize = 12.sp
            )
            TextButton(
                onClick = { state.showSettings = false },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Hide connection settings", color = Accent)
            }
        }
    } else {
        TextButton(onClick = { state.showSettings = true }) {
            Text("Connection settings", color = Accent)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.messages.isEmpty()) {
            ChatMessageBubble(
                role = "assistant",
                content = "Hi! Tell me what you would like to work toward. I’ll ask about anything important that’s missing, like a target date."
            )
        } else {
            state.messages.forEach { message ->
                ChatMessageBubble(role = message.role, content = message.content)
            }
        }
        if (state.isSending) {
            ChatMessageBubble(role = "assistant", content = "Thinking through your goal…")
        }
    }

    state.pendingDraft?.let { draft ->
        GoalDraftCard(
            draft = draft,
            onAdd = {
                try {
                    val goal = draft.toGoal()
                    state.pendingDraft = null
                    state.saveNotice = "\"${goal.name}\" was added to this plan. Remember to save the plan."
                    state.error = null
                    onSaveGoal(goal)
                } catch (error: IllegalArgumentException) {
                    state.error = error.message ?: "The goal draft contains invalid details."
                }
            },
            onDiscard = {
                state.pendingDraft = null
                state.saveNotice = null
            }
        )
    }

    state.saveNotice?.let { notice ->
        Text(notice, color = Accent, fontSize = 13.sp)
    }
    state.error?.let { message ->
        Text(message, color = ErrorColor, fontSize = 13.sp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        OutlinedTextField(
            value = state.input,
            onValueChange = { state.input = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Tell me about your goal…") },
            minLines = 1,
            maxLines = 4,
            colors = inputColors()
        )
        Button(
            onClick = {
                val userMessage = GoalChatMessage("user", state.input.trim())
                val requestMessages = (state.messages + userMessage).takeLast(20)
                state.error = null
                state.saveNotice = null
                state.isSending = true
                coroutineScope.launch {
                    try {
                        val response = sendGoalChatRequest(
                            backendUrl = state.backendUrl,
                            accessToken = state.accessToken,
                            messages = requestMessages
                        )
                        state.messages = (requestMessages + GoalChatMessage("assistant", response.reply))
                            .takeLast(40)
                        state.pendingDraft = response.goalDraft
                        state.input = ""
                    } catch (error: IOException) {
                        state.error = error.message ?: "Could not reach the AI backend."
                    } catch (error: org.json.JSONException) {
                        state.error = error.message ?: "The AI backend returned invalid data."
                    } catch (error: IllegalArgumentException) {
                        state.error = error.message ?: "Check the AI connection settings."
                    } finally {
                        state.isSending = false
                    }
                }
            },
            enabled = state.input.isNotBlank() && !state.isSending,
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Canvas
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Send")
        }
    }
}

@Composable
private fun ChatMessageBubble(role: String, content: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (role == "user") Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 540.dp),
            color = if (role == "user") PanelHighlight else Panel,
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                content,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                color = PrimaryText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun GoalDraftCard(
    draft: GoalChatDraft,
    onAdd: () -> Unit,
    onDiscard: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PanelHighlight,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeading("Goal draft", "Review before adding")
            Text(draft.name, color = PrimaryText, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            if (draft.description.isNotBlank()) {
                Text(draft.description, color = SecondaryText, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Text(
                "${draft.category}  ·  ${draft.priority.lowercase().replaceFirstChar { it.uppercase() }}  ·  Due ${draft.targetDate}",
                color = Lavender,
                fontSize = 12.sp
            )
            if (draft.steps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Steps", color = PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    draft.steps.forEachIndexed { index, step ->
                        Text("${index + 1}. $step", color = SecondaryText, fontSize = 12.sp)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onDiscard) {
                    Text("Discard", color = SecondaryText)
                }
                Button(
                    onClick = onAdd,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Canvas),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Add Goal")
                }
            }
        }
    }
}

@Composable
private fun SavedPlanListScreen(
    plans: List<SavedPlan>,
    storageError: String?,
    onLoad: (String) -> Unit,
    onBack: () -> Unit
) {
    TextButton(onClick = onBack) {
        Text("‹  Main Menu", color = Accent)
    }
    PageHeader(
        eyebrow = "PICK UP ANOTHER TIME",
        title = "Load Plan",
        subtitle = "Choose one of your saved plans."
    )
    if (plans.isEmpty()) {
        EmptyState(
            title = "No saved plans yet.",
            message = storageError ?: "Save a plan from Home and it will appear here.",
            actionLabel = "Return to main menu",
            onAction = onBack
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("Saved Plans", "${plans.size}")
            plans.forEach { savedPlan ->
                Surface(
                    onClick = { onLoad(savedPlan.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Panel
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                savedPlan.name,
                                color = PrimaryText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "${savedPlan.goals.size} goals · saved ${formatDate(savedPlan.modifiedAt)}",
                                color = SecondaryText,
                                fontSize = 12.sp
                            )
                        }
                        Text("›", color = Accent, fontSize = 28.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    plan: PlanSession,
    onUpdateStatus: (Goal, GoalStatus) -> Unit,
    onOpenGoals: () -> Unit,
    onSavePlan: () -> Unit,
    onClosePlan: () -> Unit,
    canEdit: Boolean
) {
    val goals = plan.goals
    val openGoals = goals.filter {
        it.status == GoalStatus.NOT_STARTED || it.status == GoalStatus.IN_PROGRESS
    }.sortedBy { it.targetDate }

    PageHeader(
        eyebrow = "YOUR SPACE",
        title = "Home",
        subtitle = if (plan.id == null) "New plan · not saved yet"
        else "Plan · ${plan.name}"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onSavePlan,
            modifier = Modifier.weight(1f),
            enabled = canEdit,
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Canvas),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save Plan", fontWeight = FontWeight.SemiBold)
        }
        TextButton(
            onClick = onClosePlan,
            modifier = Modifier.weight(1f)
        ) {
            Text("Close Plan", color = SecondaryText)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading(
            title = "Current Open Goals",
            detail = "${openGoals.size}"
        )
        if (openGoals.isEmpty()) {
            EmptyState(
                title = "None are created yet.",
                message = "Start with one thing you would like to make progress on.",
                actionLabel = "Create your first goal",
                onAction = onOpenGoals
            )
        } else {
            openGoals.forEach { goal ->
                GoalCard(
                    goal = goal,
                    showStatusPicker = canEdit,
                    onStatusChange = { onUpdateStatus(goal, it) }
                )
            }
        }
    }
    WeeklyProgress(goals)
}

@Composable
private fun WeeklyProgress(goals: List<Goal>) {
    val monday = weekStart(System.currentTimeMillis())
    val days = (0..6).map { offset ->
        (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
    }
    val counts = days.map { day ->
        goals.count { goal ->
            goal.status == GoalStatus.COMPLETE &&
                goal.completedAt?.let { sameDay(it, day) } == true
        }
    }
    val maxCount = counts.maxOrNull() ?: 0

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading(title = "This week", detail = "Completed goals")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Panel
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEachIndexed { index, day ->
                    val count = counts[index]
                    val fraction = if (maxCount == 0) 0.035f
                    else if (count == 0) 0.035f
                    else (count.toFloat() / maxCount).coerceIn(0.08f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            color = if (count > 0) PrimaryText else SecondaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PanelHighlight),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.56f)
                                    .fillMaxHeight(fraction)
                                    .background(Accent)
                            )
                        }
                        Text(
                            text = dayLabel(day),
                            color = SecondaryText,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalScreen(
    goals: List<Goal>,
    onCreateGoal: () -> Unit,
    onEditGoal: (Goal) -> Unit,
    onToggleStep: (Goal, String) -> Unit,
    canEdit: Boolean
) {
    PageHeader(
        eyebrow = "MAKE IT HAPPEN",
        title = "Your Goals",
        subtitle = "Give your next step a name."
    )
    Button(
        onClick = onCreateGoal,
        modifier = Modifier.fillMaxWidth(),
        enabled = canEdit,
        colors = ButtonDefaults.buttonColors(
            containerColor = Accent,
            contentColor = Canvas
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("＋   Add Goal", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 5.dp))
    }

    if (goals.isEmpty()) {
        EmptyState(
            title = "A fresh start.",
            message = "Your goals will live here. Create one whenever you are ready."
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("All Goals", "${goals.size}")
            goals.sortedWith(
                compareBy<Goal> { it.status == GoalStatus.COMPLETE || it.status == GoalStatus.ABANDONED }
                    .thenBy { it.targetDate }
            ).forEach { goal ->
                GoalCard(
                    goal = goal,
                    showStatusPicker = false,
                    showSteps = true,
                    stepsEnabled = canEdit,
                    onToggleStep = { stepId -> onToggleStep(goal, stepId) },
                    onEdit = if (canEdit) ({ onEditGoal(goal) }) else null
                )
            }
        }
    }
}

@Composable
private fun GoalEditor(
    goal: Goal?,
    onCancel: () -> Unit,
    onSave: (Goal) -> Unit
) {
    val context = LocalContext.current
    var name by rememberSaveable(goal?.id) { mutableStateOf(goal?.name.orEmpty()) }
    var description by rememberSaveable(goal?.id) { mutableStateOf(goal?.description.orEmpty()) }
    var priority by rememberSaveable(goal?.id) { mutableStateOf(goal?.priority ?: Priority.MEDIUM) }
    var status by rememberSaveable(goal?.id) { mutableStateOf(goal?.status ?: GoalStatus.NOT_STARTED) }
    var category by rememberSaveable(goal?.id) {
        mutableStateOf(goal?.category ?: goalCategories.first())
    }
    var stepTitles by rememberSaveable(goal?.id) {
        mutableStateOf(goal?.steps?.map { it.title }.orEmpty())
    }
    var targetDate by rememberSaveable(goal?.id) { mutableStateOf(goal?.targetDate) }
    var attemptedSave by rememberSaveable(goal?.id) { mutableStateOf(false) }

    PageHeader(
        eyebrow = if (goal == null) "A NEW BEGINNING" else "MAKE A CHANGE",
        title = if (goal == null) "Create a Goal" else "Edit Goal",
        subtitle = "Small, clear steps make big things doable."
    )

    FormLabel("Goal Name")
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("e.g. Take a daily walk") },
        singleLine = true,
        colors = inputColors()
    )
    if (attemptedSave && name.isBlank()) {
        ValidationText("Add a name for your goal.")
    }

    FormLabel("Description")
    OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("What would you like to accomplish?") },
        minLines = 3,
        maxLines = 5,
        colors = inputColors()
    )

    FormLabel("Steps to achieve this goal")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Check steps off from the Goal screen.", color = SecondaryText, fontSize = 12.sp)
        if (stepTitles.isEmpty()) {
            Text("No steps added yet.", color = SecondaryText, fontSize = 13.sp)
        }
        stepTitles.forEachIndexed { index, title ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { updatedTitle ->
                        stepTitles = stepTitles.toMutableList().apply {
                            this[index] = updatedTitle
                        }
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Step ${index + 1}") },
                    singleLine = true,
                    colors = inputColors()
                )
                TextButton(
                    onClick = {
                        stepTitles = stepTitles.filterIndexed { stepIndex, _ -> stepIndex != index }
                    }
                ) {
                    Text("Remove", color = WarmAccent, fontSize = 12.sp)
                }
            }
        }
        Button(
            onClick = { stepTitles = stepTitles + "" },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PanelHighlight,
                contentColor = Accent
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("＋  Add Step")
        }
    }

    FormLabel("Priority")
    ChoiceRow(
        options = Priority.values().toList(),
        selected = priority,
        label = { it.label },
        onSelect = { priority = it }
    )

    FormLabel("Target Date")
    Button(
        onClick = {
            val initial = Calendar.getInstance().apply {
                timeInMillis = targetDate ?: System.currentTimeMillis()
            }
            DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    targetDate = Calendar.getInstance().apply {
                        clear()
                        set(year, month, dayOfMonth)
                    }.timeInMillis
                },
                initial.get(Calendar.YEAR),
                initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH)
            ).show()
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = Panel,
            contentColor = if (targetDate == null) SecondaryText else PrimaryText
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(targetDate?.let(::formatDate) ?: "Select a date")
    }
    if (attemptedSave && targetDate == null) {
        ValidationText("Choose a target date.")
    }

    FormLabel("Space")
    var categoryMenuExpanded by remember(goal?.id) { mutableStateOf(false) }
    Box {
        Button(
            onClick = { categoryMenuExpanded = true },
            colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = PrimaryText),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(category)
        }
        DropdownMenu(
            expanded = categoryMenuExpanded,
            onDismissRequest = { categoryMenuExpanded = false }
        ) {
            goalCategories.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        category = option
                        categoryMenuExpanded = false
                    }
                )
            }
        }
    }

    FormLabel("Status")
    ChoiceRow(
        options = GoalStatus.values().toList(),
        selected = status,
        label = { it.label },
        onSelect = { status = it }
    )

    Spacer(Modifier.height(4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onCancel,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = PrimaryText),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Cancel")
        }
        Button(
            onClick = {
                attemptedSave = true
                val selectedTargetDate = targetDate
                if (name.isNotBlank() && selectedTargetDate != null) {
                    val updatedGoal = Goal(
                        id = goal?.id ?: java.util.UUID.randomUUID().toString(),
                        name = name.trim(),
                        description = description.trim(),
                        priority = priority,
                        targetDate = selectedTargetDate,
                        category = category,
                        status = status,
                        createdAt = goal?.createdAt ?: System.currentTimeMillis(),
                        completedAt = if (status == GoalStatus.COMPLETE) {
                            goal?.completedAt ?: System.currentTimeMillis()
                        } else {
                            null
                        },
                        steps = parseGoalSteps(stepTitles, goal?.steps.orEmpty())
                    )
                    onSave(updatedGoal)
                }
            },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Canvas,
                disabledContainerColor = PanelHighlight,
                disabledContentColor = SecondaryText
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (goal == null) "Add Goal" else "Save Changes")
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option), fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent.copy(alpha = 0.18f),
                    selectedLabelColor = Accent,
                    containerColor = Panel,
                    labelColor = SecondaryText
                )
            )
        }
    }
}

@Composable
private fun GoalHistoryScreen(goals: List<Goal>) {
    var period by rememberSaveable { mutableStateOf(HistoryPeriod.WEEK) }
    var periodAnchor by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    val (periodStart, periodEnd) = periodBounds(period, periodAnchor)
    val currentPeriodStart = periodBounds(period, System.currentTimeMillis()).first
    val nextPeriodStart = periodBounds(period, shiftPeriod(periodAnchor, period, 1)).first
    val completedGoals = goals
        .filter { it.status == GoalStatus.COMPLETE }
        .filter { goal ->
            val completedAt = goal.completedAt
            completedAt != null && completedAt >= periodStart && completedAt < periodEnd
        }
        .sortedByDescending { it.completedAt }
    val groupedGoals = completedGoals.groupBy { weekStart(it.completedAt!!).timeInMillis }

    PageHeader(
        eyebrow = "LOOK HOW FAR YOU HAVE COME",
        title = "Goal History",
        subtitle = "Completed goals, collected as proof of progress."
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryPeriod.values().forEach { option ->
            FilterChip(
                selected = option == period,
                onClick = { period = option },
                label = { Text(option.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent.copy(alpha = 0.18f),
                    selectedLabelColor = Accent,
                    containerColor = Panel,
                    labelColor = SecondaryText
                )
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PeriodArrow(
            label = "‹",
            enabled = true,
            onClick = { periodAnchor = shiftPeriod(periodAnchor, period, -1) }
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = periodLabel(period, periodAnchor),
                color = PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${completedGoals.size} completed",
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
        PeriodArrow(
            label = "›",
            enabled = nextPeriodStart <= currentPeriodStart,
            onClick = { periodAnchor = shiftPeriod(periodAnchor, period, 1) }
        )
    }

    if (completedGoals.isEmpty()) {
        EmptyState(
            title = "Your next win is waiting.",
            message = "Goals you complete will appear here, grouped by week."
        )
    } else {
        groupedGoals.toSortedMap(compareByDescending { it }).forEach { (week, weekGoals) ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(title = "Week of ${formatShortDate(week)}", detail = "${weekGoals.size}")
                weekGoals.forEach { goal ->
                    GoalCard(goal = goal, showStatusPicker = false)
                }
            }
        }
    }
}

@Composable
private fun PeriodArrow(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = Panel,
            contentColor = PrimaryText,
            disabledContainerColor = Panel,
            disabledContentColor = SecondaryText.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(label, fontSize = 20.sp)
    }
}

@Composable
private fun GoalCard(
    goal: Goal,
    showStatusPicker: Boolean = true,
    showSteps: Boolean = false,
    stepsEnabled: Boolean = true,
    onStatusChange: (GoalStatus) -> Unit = {},
    onToggleStep: (String) -> Unit = {},
    onEdit: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Panel
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(goal.name, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (goal.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(goal.description, color = SecondaryText, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
                if (onEdit != null) {
                    TextButton(onClick = onEdit) {
                        Text("Edit", color = Accent)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetadataPill(goal.category, Lavender)
                MetadataPill("${goal.priority.label} priority", priorityColor(goal.priority))
                MetadataPill("Due ${formatDate(goal.targetDate)}", SecondaryText)
            }

            if (goal.steps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Progress", color = SecondaryText, fontSize = 12.sp)
                        Text(
                            "${goal.progressPercent}% · ${goal.steps.count { it.isComplete }}/${goal.steps.size} steps",
                            color = Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(PanelHighlight),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (goal.progress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(goal.progress)
                                    .fillMaxHeight()
                                    .background(Accent)
                            )
                        }
                    }
                }
            }

            if (showSteps && goal.steps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeading("Steps", "${goal.steps.count { it.isComplete }}/${goal.steps.size}")
                    goal.steps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = step.isComplete,
                                onCheckedChange = if (stepsEnabled) {
                                    { onToggleStep(step.id) }
                                } else {
                                    null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Accent,
                                    checkmarkColor = Canvas,
                                    uncheckedColor = SecondaryText
                                )
                            )
                            Text(
                                text = step.title,
                                color = if (step.isComplete) SecondaryText else PrimaryText,
                                textDecoration = if (step.isComplete) TextDecoration.LineThrough else null,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (showStatusPicker) {
                StatusPicker(status = goal.status, onStatusChange = onStatusChange)
            } else {
                MetadataPill(goal.status.label, statusColor(goal.status))
            }
        }
    }
}

@Composable
private fun StatusPicker(
    status: GoalStatus,
    onStatusChange: (GoalStatus) -> Unit
) {
    var expanded by remember(status) { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = statusColor(status).copy(alpha = 0.15f)
        ) {
            Text(
                text = "Status · ${status.label}   ▾",
                color = statusColor(status),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GoalStatus.values().forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onStatusChange(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun MetadataPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PageHeader(eyebrow: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            eyebrow.uppercase(),
            color = Accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp
        )
        Text(
            title,
            color = PrimaryText,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.8).sp
        )
        Text(subtitle, color = SecondaryText, fontSize = 14.sp, lineHeight = 21.sp)
    }
}

@Composable
private fun SectionHeading(title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = PrimaryText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = SecondaryText, fontSize = 12.sp)
    }
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Panel
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(message, color = SecondaryText, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Canvas),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun StorageErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ErrorColor.copy(alpha = 0.12f)
    ) {
        Text(
            message,
            color = ErrorColor,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun FormLabel(label: String) {
    Text(label, color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun ValidationText(message: String) {
    Text(message, color = ErrorColor, fontSize = 12.sp)
}

@Composable
private fun inputColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PrimaryText,
    unfocusedTextColor = PrimaryText,
    focusedContainerColor = Panel,
    unfocusedContainerColor = Panel,
    focusedBorderColor = Accent,
    unfocusedBorderColor = PanelHighlight,
    focusedLabelColor = Accent,
    unfocusedLabelColor = SecondaryText,
    focusedPlaceholderColor = SecondaryText,
    unfocusedPlaceholderColor = SecondaryText,
    cursorColor = Accent
)

@Composable
private fun navigationColors() = androidx.compose.material3.NavigationBarItemDefaults.colors(
    selectedIconColor = Accent,
    selectedTextColor = Accent,
    indicatorColor = Accent.copy(alpha = 0.12f),
    unselectedIconColor = SecondaryText,
    unselectedTextColor = SecondaryText
)

private fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.HIGH -> WarmAccent
    Priority.MEDIUM -> Lavender
    Priority.LOW -> SecondaryText
}

private fun statusColor(status: GoalStatus): Color = when (status) {
    GoalStatus.NOT_STARTED -> SecondaryText
    GoalStatus.IN_PROGRESS -> Lavender
    GoalStatus.COMPLETE -> Accent
    GoalStatus.ABANDONED -> WarmAccent
}

private fun parseGoalSteps(titles: List<String>, existingSteps: List<GoalStep>): List<GoalStep> {
    val reusableSteps = existingSteps.groupBy { it.title }
        .mapValues { (_, steps) -> steps.toMutableList() }
    return titles.asSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .map { title ->
            val matches = reusableSteps[title]
            if (matches.isNullOrEmpty()) {
                GoalStep(title = title)
            } else {
                matches.removeAt(0)
            }
        }
        .toList()
}

private fun weekStart(timeInMillis: Long): Calendar {
    val calendar = Calendar.getInstance().apply {
        this.timeInMillis = timeInMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val daysSinceMonday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    calendar.add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
    return calendar
}

private fun sameDay(timeInMillis: Long, day: Calendar): Boolean {
    val candidate = Calendar.getInstance().apply { this.timeInMillis = timeInMillis }
    return candidate.get(Calendar.YEAR) == day.get(Calendar.YEAR) &&
        candidate.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR)
}

private fun periodBounds(period: HistoryPeriod, anchor: Long): Pair<Long, Long> {
    val start = when (period) {
        HistoryPeriod.WEEK -> weekStart(anchor)
        HistoryPeriod.MONTH -> Calendar.getInstance().apply {
            timeInMillis = anchor
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        HistoryPeriod.YEAR -> Calendar.getInstance().apply {
            timeInMillis = anchor
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val end = (start.clone() as Calendar).apply {
        when (period) {
            HistoryPeriod.WEEK -> add(Calendar.WEEK_OF_YEAR, 1)
            HistoryPeriod.MONTH -> add(Calendar.MONTH, 1)
            HistoryPeriod.YEAR -> add(Calendar.YEAR, 1)
        }
    }
    return start.timeInMillis to end.timeInMillis
}

private fun shiftPeriod(anchor: Long, period: HistoryPeriod, amount: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = periodBounds(period, anchor).first
        when (period) {
            HistoryPeriod.WEEK -> add(Calendar.WEEK_OF_YEAR, amount)
            HistoryPeriod.MONTH -> add(Calendar.MONTH, amount)
            HistoryPeriod.YEAR -> add(Calendar.YEAR, amount)
        }
    }.timeInMillis

private fun periodLabel(period: HistoryPeriod, anchor: Long): String {
    val (start, _) = periodBounds(period, anchor)
    val pattern = when (period) {
        HistoryPeriod.WEEK -> "'Week of' MMM d, yyyy"
        HistoryPeriod.MONTH -> "MMMM yyyy"
        HistoryPeriod.YEAR -> "yyyy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(start))
}

private fun formatDate(timeInMillis: Long): String =
    SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(timeInMillis))

private fun formatShortDate(timeInMillis: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timeInMillis))

private fun dayLabel(day: Calendar): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(day.time)
