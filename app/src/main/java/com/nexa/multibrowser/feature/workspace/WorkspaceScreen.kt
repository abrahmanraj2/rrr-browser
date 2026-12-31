package com.nexa.multibrowser.feature.workspace

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.nexa.multibrowser.core.browser.BrowserState
import com.nexa.multibrowser.core.browser.EditableField
import com.nexa.multibrowser.core.browser.ProfileController
import com.nexa.multibrowser.core.browser.UrlUtil
import com.nexa.multibrowser.core.model.AddressHistoryEntity
import com.nexa.multibrowser.core.model.ProfileEntity
import com.nexa.multibrowser.core.repository.NexaRepository
import com.nexa.multibrowser.ui.theme.NexaCard
import com.nexa.multibrowser.ui.theme.NexaCardLight
import com.nexa.multibrowser.ui.theme.NexaCyan
import com.nexa.multibrowser.ui.theme.NexaGreen
import com.nexa.multibrowser.ui.theme.NexaPurple

@Composable
fun WorkspaceScreen(
    controllers: List<ProfileController>,
    profiles: List<ProfileEntity>,
    repository: NexaRepository,
    state: WorkspaceUiState,
    onStateChange: (WorkspaceUiState) -> Unit,
    onOpenSection: (Int) -> Unit,
    onApplyZoomToAll: (Int) -> Unit,
    onPageZoomChanged: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val profileNames = profiles.associateBy { it.id }
    val ordered = state.orderedProfiles()
    val hostInputFocused = { controllers.forEach { it.setPageFocusable(false) } }
    val pageActivated: (Int) -> Unit = { profileId ->
        controllers.forEach { it.setPageFocusable(it.profileId == profileId) }
        onStateChange(state.select(profileId))
    }
    if (state.maximized != null) {
        Box(modifier.fillMaxSize().padding(8.dp)) {
            ProfileCard(
                controller = controllers[state.maximized!! - 1],
                profile = profileNames[state.maximized!!],
                repository = repository,
                slot = state.slots.indexOf(state.maximized!!),
                state = state,
                onStateChange = onStateChange,
                onOpenSection = onOpenSection,
                onApplyZoomToAll = onApplyZoomToAll,
                onPageZoomChanged = onPageZoomChanged,
                onHostInputFocused = hostInputFocused,
                onPageActivated = pageActivated,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        BoxWithConstraints(modifier.fillMaxSize()) {
            // Two padding gaps and one inter-row gap must share the available height.
            // This keeps all four surfaces simultaneously visible on normal phones.
            val cellHeight = ((maxHeight - 24.dp) / 2).coerceAtLeast(180.dp)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ordered, key = { it }) { profileId ->
                    ProfileCard(
                        controller = controllers[profileId - 1],
                        profile = profileNames[profileId],
                        repository = repository,
                        slot = state.slots.indexOf(profileId),
                        state = state,
                        onStateChange = onStateChange,
                        onOpenSection = onOpenSection,
                        onApplyZoomToAll = onApplyZoomToAll,
                        onPageZoomChanged = onPageZoomChanged,
                        onHostInputFocused = hostInputFocused,
                        onPageActivated = pageActivated,
                        modifier = Modifier.fillMaxWidth().height(
                            if (profileId in state.minimized) 116.dp else cellHeight
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    controller: ProfileController,
    profile: ProfileEntity?,
    repository: NexaRepository,
    slot: Int,
    state: WorkspaceUiState,
    onStateChange: (WorkspaceUiState) -> Unit,
    onOpenSection: (Int) -> Unit,
    onApplyZoomToAll: (Int) -> Unit,
    onPageZoomChanged: (Int, Int) -> Unit,
    onHostInputFocused: () -> Unit,
    onPageActivated: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val browserState by controller.state.collectAsState(initial = BrowserState(controller.profileId))
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val active = state.activeProfile == controller.profileId
    var address by remember(controller.profileId) { mutableStateOf(browserState.url) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showCookies by remember { mutableStateOf(false) }
    var showZoom by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var editableField by remember(controller.profileId) { mutableStateOf<EditableField?>(null) }
    var addressFocused by remember { mutableStateOf(false) }
    val history by remember(controller.profileId) { repository.addressHistory(controller.profileId) }
        .collectAsState(initial = emptyList())
    val dbScope = rememberCoroutineScope()
    LaunchedEffect(browserState.url) {
        address = browserState.url
    }

    DisposableEffect(controller, onPageActivated) {
        val pageTouched = {
            focusManager.clearFocus()
            onPageActivated(controller.profileId)
        }
        controller.onPageTouched = pageTouched
        onDispose {
            // A replacement card may already have installed its callback during
            // a slot swap; do not clear that newer callback during old cleanup.
            if (controller.onPageTouched === pageTouched) controller.onPageTouched = null
        }
    }

    DisposableEffect(controller) {
        val editorCallback: (EditableField) -> Unit = { field ->
            // Yield the renderer window so the Compose editor and IME are visible.
            controller.setPageFocusable(false)
            editableField = field
        }
        controller.onEditableField = editorCallback
        onDispose {
            if (controller.onEditableField === editorCallback) {
                controller.onEditableField = null
            }
        }
    }

    val borderColor = if (active) NexaGreen else NexaPurple
    Card(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = NexaCard)
    ) {
        Column(Modifier.fillMaxSize().padding(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(8.dp)
                        .background(if (active) NexaGreen else MaterialTheme.colorScheme.primary, CircleShape)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "W${slot + 1} · P0${controller.profileId}  ${profile?.name ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.minimized.contains(controller.profileId)) {
                    IconButton(onClick = { onStateChange(state.restore(controller.profileId)) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Restore", modifier = Modifier.size(15.dp))
                    }
                } else {
                    IconButton(onClick = { onStateChange(state.minimize(controller.profileId)) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Minimize", modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = { onStateChange(state.maximize(controller.profileId)) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Maximize", modifier = Modifier.size(15.dp))
                    }
                }
                IconButton(onClick = {
                    onHostInputFocused()
                    menuExpanded = true
                }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Advanced menu", modifier = Modifier.size(16.dp))
                }
            }

            if (!state.minimized.contains(controller.profileId)) {
                Box(Modifier.fillMaxWidth()) {
                    CompactAddressField(
                        value = address,
                        onValueChange = { address = it },
                        onGo = {
                            onHostInputFocused()
                            controller.navigate(address)
                            addressFocused = false
                        },
                        onHostInputFocused = onHostInputFocused,
                        secure = browserState.secure,
                        focused = addressFocused,
                        onFocusedChanged = { addressFocused = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    val suggestions = remember(history, address) {
                        if (address.isBlank()) history
                        else history.filter { it.url.contains(address, ignoreCase = true) }
                    }.take(6)
                    if (addressFocused && suggestions.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().offset(y = 42.dp).zIndex(8f),
                            colors = CardDefaults.cardColors(containerColor = NexaCardLight)
                        ) {
                            LazyColumn(Modifier.heightIn(max = 180.dp)) {
                                items(suggestions, key = { it.id }) { entry ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Text(
                                            entry.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                                                .clickable {
                                                    onHostInputFocused()
                                                    controller.navigate(entry.url)
                                                    addressFocused = false
                                                }
                                        )
                                        IconButton(onClick = {
                                            address = entry.url
                                        }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(12.dp))
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(entry.url))
                                        }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(12.dp))
                                        }
                                        IconButton(onClick = {
                                            dbScope.launch { repository.deleteAddressHistory(entry) }
                                        }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavButton(Icons.Default.ArrowBack, "Back", browserState.canGoBack) {
                        onHostInputFocused()
                        controller.back()
                    }
                    NavButton(Icons.Default.ArrowForward, "Forward", browserState.canGoForward) {
                        onHostInputFocused()
                        controller.forward()
                    }
                    NavButton(Icons.Default.Refresh, "Reload", true) {
                        onHostInputFocused()
                        controller.reload()
                    }
                    NavButton(Icons.Default.Home, "Home", true) {
                        onHostInputFocused()
                        controller.appHome()
                    }
                    NavButton(Icons.Default.Clear, "Stop", browserState.loading) {
                        onHostInputFocused()
                        controller.stop()
                    }
                    NavButton(Icons.Default.Send, "Go", true) {
                        onHostInputFocused()
                        controller.navigate(address)
                    }
                }
                key(controller.profileId) {
                    ProfileSurface(
                        controller = controller,
                        modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp))
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(browserState.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("P0${controller.profileId} session preserved", style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (browserState.secure) Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                Text(
                    browserState.error ?: browserState.title,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                Text("${browserState.pageZoom}% · ${browserState.progress}%", style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (menuExpanded) {
        AlertDialog(
            onDismissRequest = { menuExpanded = false },
            title = { Text("P0${controller.profileId} controls") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            val pageUrl = browserState.url
                            if (!UrlUtil.isWebUrl(pageUrl)) {
                                android.widget.Toast.makeText(context, "Open a web page first", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                controller.requestCookies(pageUrl) { value ->
                                    if (value.isBlank()) {
                                        android.widget.Toast.makeText(context, "No cookies returned", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        clipboard.setText(AnnotatedString(value))
                                        android.widget.Toast.makeText(context, "Cookies copied", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    ) { Text("Copy cookies (one tap)") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            showCookies = true
                        }
                    ) { Text("Cookie tools") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            controller.appHome()
                        }
                    ) { Text("App Home · saved shortcuts") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            showZoom = true
                        }
                    ) { Text("Page size / zoom") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            confirmClear = true
                        }
                    ) { Text("Clear website data…") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            onOpenSection(3)
                        }
                    ) { Text("User Agent manager") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            onOpenSection(4)
                        }
                    ) { Text("Language & proxy") }
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuExpanded = false
                            onOpenSection(2)
                        }
                    ) { Text("Extensions status") }
                    if (state.slots.size == 4) {
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                menuExpanded = false
                                val next = state.slots[(slot + 1) % state.slots.size]
                                onStateChange(state.swap(controller.profileId, next))
                            }
                        ) { Text("Swap with next window") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { menuExpanded = false }) { Text("Close") }
            }
        )
    }

    editableField?.let { field ->
        PageInputDialog(
            field = field,
            onDismiss = { editableField = null },
            onApply = { value ->
                controller.setEditableFieldValue(field.key, value)
                editableField = null
            }
        )
    }

    if (showCookies) {
        CookieToolsDialog(controller, browserState.url, onDismiss = { showCookies = false })
    }
    if (showZoom) {
        PageZoomDialog(
            controller = controller,
            initialZoom = browserState.pageZoom,
            onApplyAll = onApplyZoomToAll,
            onZoomChanged = { zoom -> onPageZoomChanged(controller.profileId, zoom) },
            onDismiss = { showZoom = false }
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear P0${controller.profileId} website data?") },
            text = { Text("This clears cookies, cache, history and available web storage in this profile only. Other profiles are not targeted.") },
            confirmButton = {
                TextButton(onClick = {
                    controller.clearWebsiteData()
                    confirmClear = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } }
        )
    }
}

/** Compact single-line URL/search field with IME Go and an explicit Go button. */
@Composable
private fun CompactAddressField(
    value: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit,
    onHostInputFocused: () -> Unit,
    secure: Boolean,
    focused: Boolean,
    onFocusedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(
            onGo = { onGo() },
            onDone = { onGo() }
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) NexaCardLight else NexaCard)
            .border(
                1.dp,
                if (focused) NexaCyan else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp)
            .onFocusChanged {
                onFocusedChanged(it.isFocused)
                if (it.isFocused) {
                    onHostInputFocused()
                    requestHostKeyboard(context)
                }
            },
        decorationBox = { innerTextField ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (secure) {
                    Icon(Icons.Default.Lock, contentDescription = "Secure", modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Box(Modifier.weight(1f)) { innerTextField() }
                IconButton(onClick = onGo, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Send, contentDescription = "Go", modifier = Modifier.size(15.dp))
                }
            }
        }
    )
}

/** Let a host Activity editor receive the IME after a renderer window yields
 * focus. This handoff is required on every API level with the Dialog path. */
private fun requestHostKeyboard(context: Context) {
    val activity = findActivity(context) ?: return
    val window = activity.window
    window.setSoftInputMode(
        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    )
    window.decorView.post {
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
    }
}

private tailrec fun findActivity(context: Context): Activity? = when (context) {
    is Activity -> context
    is ContextWrapper -> findActivity(context.baseContext)
    else -> null
}

@Composable
private fun NavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(27.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(15.dp))
    }
}
