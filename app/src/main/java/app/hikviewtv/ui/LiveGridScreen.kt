package app.hikviewtv.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.hikviewtv.nvr.AUTO_CYCLE_PRESETS_SECONDS
import app.hikviewtv.nvr.CameraChannel
import app.hikviewtv.nvr.GridLayout
import app.hikviewtv.nvr.MAX_AUTO_CYCLE_SECONDS
import app.hikviewtv.nvr.MIN_AUTO_CYCLE_SECONDS
import app.hikviewtv.nvr.NvrProfile
import app.hikviewtv.nvr.formatAutoCycleSeconds
import app.hikviewtv.player.StreamStatus
import app.hikviewtv.player.VlcVideoSurface
import kotlinx.coroutines.delay

@Composable
fun LiveGridScreen(
    state: HikViewUiState,
    viewModel: HikViewViewModel,
    showControlsOverlay: Boolean,
    onDismissControls: () -> Unit,
    onEnterPip: (Int) -> Unit
) {
    val profile = state.activeProfile
    val layout = state.activeGridLayout
    val allChannels = state.channels
    val channels = state.displayGridChannels
    val pageSize = layout.pageSize
    val totalPages = state.totalGridPages
    val safePage = state.gridPage.coerceIn(0, totalPages - 1)
    val pageStart = safePage * pageSize
    val visibleChannels = channels.drop(pageStart).take(pageSize)

    val autoCycleEnabled = state.activeAutoCycleEnabled
    val autoCycleIntervalSeconds = state.activeAutoCycleIntervalSeconds

    val firstTileFocus = remember { FocusRequester() }
    var showHintBar by remember { mutableStateOf(true) }
    var showCameraPicker by remember { mutableStateOf(false) }
    var showCycleDialog by remember { mutableStateOf(false) }
    var showNvrSwitcher by remember { mutableStateOf(false) }
    var isTopBarFocused by remember { mutableStateOf(false) }
    var hasGridTileFocus by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            isStarted = true
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                isStarted = false
            }
        }
    }

    val anyDialogOpen = showCameraPicker || showCycleDialog || showNvrSwitcher
    val autoCycleActive = isStarted &&
        totalPages > 1 &&
        autoCycleEnabled &&
        !anyDialogOpen &&
        channels.isNotEmpty()

    var secondsRemaining by remember(autoCycleIntervalSeconds) {
        mutableIntStateOf(autoCycleIntervalSeconds)
    }

    LaunchedEffect(autoCycleActive, safePage, autoCycleIntervalSeconds, state.autoCycleResetNonce) {
        secondsRemaining = autoCycleIntervalSeconds
        if (!autoCycleActive) return@LaunchedEffect
        while (secondsRemaining > 0) {
            delay(1_000L)
            secondsRemaining -= 1
        }
        viewModel.stepGridPage(1, manual = false)
    }

    LaunchedEffect(Unit) {
        delay(6_000L)
        showHintBar = false
    }

    LaunchedEffect(visibleChannels.size, showControlsOverlay, anyDialogOpen) {
        if (!showControlsOverlay && !anyDialogOpen && visibleChannels.isNotEmpty() && !isTopBarFocused) {
            delay(40L)
            runCatching { firstTileFocus.requestFocus() }
        }
    }

    LaunchedEffect(safePage) {
        if (!anyDialogOpen && !isTopBarFocused && visibleChannels.isNotEmpty()) {
            delay(60L)
            if (!isTopBarFocused && !hasGridTileFocus) {
                runCatching { firstTileFocus.requestFocus() }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvPalette.Bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp white Swiss top bar with Hikvision Lava Red brand accent line
            Surface(
                color = TvPalette.Surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isTopBarFocused = it.hasFocus }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(TvPalette.Accent)
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isCompactWidth = maxWidth < 910.dp
                        val ultraTight = isCompactWidth && totalPages > 1

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isCompactWidth) 10.dp else 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Brand + clickable NVR / Multi-NVR switcher (keeps readable width across 720p, 1080p, 4K)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusDot(
                                    color = if (state.isMultiNvrMode) TvPalette.Accent else TvPalette.LiveGreen,
                                    size = 8.dp
                                )
                                TvPillButton(
                                    label = state.activeHeaderTitle,
                                    icon = if (state.isMultiNvrMode) Icons.Default.Layers else null,
                                    trailingIcon = Icons.Default.KeyboardArrowDown,
                                    selected = state.isMultiNvrMode,
                                    compact = true,
                                    modifier = Modifier.weight(1f, fill = false),
                                    onClick = { showNvrSwitcher = true }
                                )
                                if (allChannels.isNotEmpty() && !ultraTight) {
                                    val countText = if (channels.size != allChannels.size) {
                                        "${channels.size}/${allChannels.size}"
                                    } else {
                                        "${channels.size} ch"
                                    }
                                    Surface(
                                        color = TvPalette.SurfaceHigh,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = countText,
                                            color = TvPalette.TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Controls strip
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (ultraTight) 3.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Segmented layout selector
                                Surface(
                                    color = TvPalette.SurfaceHigh,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, TvPalette.Border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GridLayout.entries.forEach { gridOption ->
                                            TvPillButton(
                                                label = gridOption.label,
                                                selected = layout == gridOption,
                                                compact = true,
                                                onClick = {
                                                    viewModel.setGridLayout(gridOption)
                                                    onDismissControls()
                                                }
                                            )
                                        }
                                    }
                                }

                                if (totalPages > 1) {
                                    TvPillButton(
                                        label = "",
                                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        compact = true,
                                        onClick = { viewModel.stepGridPage(-1, manual = true) }
                                    )
                                    TvPillButton(
                                        label = "${safePage + 1}/$totalPages",
                                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        compact = true,
                                        onClick = { viewModel.stepGridPage(1, manual = true) }
                                    )
                                    TvPillButton(
                                        label = if (autoCycleEnabled) "${secondsRemaining}s" else if (ultraTight) "" else "Cycle",
                                        icon = if (autoCycleEnabled) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        selected = autoCycleEnabled,
                                        compact = true,
                                        onClick = { viewModel.toggleAutoCycle() }
                                    )
                                    TvPillButton(
                                        label = formatAutoCycleSeconds(autoCycleIntervalSeconds),
                                        icon = if (ultraTight) null else Icons.Default.Timer,
                                        compact = true,
                                        onClick = { showCycleDialog = true }
                                    )
                                }

                                if (allChannels.size > 1) {
                                    TvPillButton(
                                        label = if (ultraTight) "" else "Cams",
                                        icon = Icons.Default.GridView,
                                        selected = state.hasCustomGridSelection,
                                        compact = true,
                                        onClick = { showCameraPicker = true }
                                    )
                                }
                                if (channels.isNotEmpty()) {
                                    TvPillButton(
                                        label = if (ultraTight) "" else "PiP",
                                        icon = Icons.Default.PictureInPictureAlt,
                                        compact = true,
                                        onClick = { onEnterPip(viewModel.currentSingleCameraIndex()) }
                                    )
                                }
                                TvPillButton(
                                    label = if (ultraTight) "" else "Clips",
                                    icon = Icons.Default.History,
                                    compact = true,
                                    onClick = { viewModel.openPlayback() }
                                )
                                TvPillButton(
                                    label = if (totalPages > 1 || isCompactWidth) "" else "Refresh",
                                    icon = Icons.Default.Refresh,
                                    compact = true,
                                    onClick = { viewModel.refreshLiveStreams() }
                                )
                                TvPillButton(
                                    label = if (ultraTight) "" else "NVR",
                                    icon = Icons.Default.Settings,
                                    compact = true,
                                    onClick = { viewModel.openSetup(profile) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = TvPalette.Border)
                }
            }

            if (!state.partialNvrWarning.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFFFBEB),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.partialNvrWarning,
                        color = TvPalette.WarningAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            }

            // Camera Grid Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(6.dp)
                    .onFocusChanged { hasGridTileFocus = it.hasFocus }
            ) {
                when {
                    state.isLoadingChannels && channels.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = TvPalette.Accent)
                            Text(
                                text = if (state.isMultiNvrMode) {
                                    "Connecting to ${state.configuredProfiles.size} NVRs..."
                                } else {
                                    "Connecting to ${profile?.host.orEmpty()}..."
                                },
                                color = TvPalette.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    channels.isEmpty() -> {
                        Surface(
                            color = TvPalette.Surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TvPalette.Border),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideocamOff,
                                    contentDescription = null,
                                    tint = TvPalette.TextSecondary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = state.channelError ?: "No cameras available.",
                                    color = TvPalette.TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TvPillButton(
                                        label = "Retry",
                                        icon = Icons.Default.Refresh,
                                        onClick = { viewModel.refreshLiveStreams() }
                                    )
                                    TvPillButton(
                                        label = "Open Setup",
                                        icon = Icons.Default.Settings,
                                        primary = true,
                                        onClick = { viewModel.openSetup(profile) }
                                    )
                                }
                            }
                        }
                    }
                    layout == GridLayout.SPOTLIGHT_1_PLUS_7 -> {
                        val heroChannel = visibleChannels.getOrNull(0)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(3f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (heroChannel != null) {
                                    CameraGridTile(
                                        channel = heroChannel,
                                        rtspUrl = viewModel.buildLiveRtspUrl(heroChannel, subStream = true),
                                        useTcp = viewModel.useTcpFor(heroChannel),
                                        reconnectKey = state.streamRefreshNonce,
                                        isMultiCamera = true,
                                        showNvrTag = state.isMultiNvrMode,
                                        startupDelayMs = 0L,
                                        focusActionLabel = "OK • Full Screen",
                                        modifier = Modifier
                                            .weight(3f)
                                            .fillMaxHeight()
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    viewModel.onGridChannelFocused(heroChannel)
                                                }
                                            }
                                            .focusRequester(firstTileFocus),
                                        onClick = { viewModel.openFullScreenForChannel(heroChannel) }
                                    )
                                } else {
                                    EmptyCameraSlot(
                                        modifier = Modifier
                                            .weight(3f)
                                            .fillMaxHeight()
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (slotIdx in 1..3) {
                                        val ch = visibleChannels.getOrNull(slotIdx)
                                        if (ch != null) {
                                            CameraGridTile(
                                                channel = ch,
                                                rtspUrl = viewModel.buildLiveRtspUrl(ch, subStream = true),
                                                useTcp = viewModel.useTcpFor(ch),
                                                reconnectKey = state.streamRefreshNonce,
                                                isMultiCamera = true,
                                                showNvrTag = state.isMultiNvrMode,
                                                compactTile = true,
                                                startupDelayMs = slotIdx * 280L,
                                                focusActionLabel = "OK • Make Main",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .onFocusChanged { focusState ->
                                                        if (focusState.isFocused) {
                                                            viewModel.onGridChannelFocused(ch)
                                                        }
                                                    },
                                                onClick = { viewModel.promoteToSpotlight(ch) }
                                            )
                                        } else {
                                            EmptyCameraSlot(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (slotIdx in 4..7) {
                                    val ch = visibleChannels.getOrNull(slotIdx)
                                    if (ch != null) {
                                        CameraGridTile(
                                            channel = ch,
                                            rtspUrl = viewModel.buildLiveRtspUrl(ch, subStream = true),
                                            useTcp = viewModel.useTcpFor(ch),
                                            reconnectKey = state.streamRefreshNonce,
                                            isMultiCamera = true,
                                            showNvrTag = state.isMultiNvrMode,
                                            compactTile = true,
                                            startupDelayMs = slotIdx * 280L,
                                            focusActionLabel = "OK • Make Main",
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        viewModel.onGridChannelFocused(ch)
                                                    }
                                                },
                                            onClick = { viewModel.promoteToSpotlight(ch) }
                                        )
                                    } else {
                                        EmptyCameraSlot(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val isMultiCamera = layout != GridLayout.SINGLE
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (row in 0 until layout.rows) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (col in 0 until layout.columns) {
                                        val slotIdx = row * layout.columns + col
                                        val channel = visibleChannels.getOrNull(slotIdx)
                                        val channelProfile = state.resolveProfileFor(channel)
                                        if (channel != null && channelProfile != null) {
                                            val isHdGrid = layout == GridLayout.GRID_2X2 && !channelProfile.preferSubStreamInFullScreen
                                            val useSubStream = if (layout == GridLayout.GRID_2X2) {
                                                channelProfile.preferSubStreamInFullScreen
                                            } else {
                                                isMultiCamera || channelProfile.preferSubStreamInFullScreen
                                            }
                                            val rtspUrl = viewModel.buildLiveRtspUrl(channel, subStream = useSubStream)
                                            CameraGridTile(
                                                channel = channel,
                                                rtspUrl = rtspUrl,
                                                useTcp = channelProfile.useTcpTransport,
                                                reconnectKey = state.streamRefreshNonce,
                                                isMultiCamera = isMultiCamera,
                                                forceHd = isHdGrid,
                                                showNvrTag = state.isMultiNvrMode,
                                                startupDelayMs = if (isMultiCamera) slotIdx * 280L else 0L,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .onFocusChanged { focusState ->
                                                        if (focusState.isFocused) {
                                                            viewModel.onGridChannelFocused(channel)
                                                        }
                                                    }
                                                    .then(if (slotIdx == 0) Modifier.focusRequester(firstTileFocus) else Modifier),
                                                onClick = { viewModel.openFullScreenForChannel(channel) }
                                            )
                                        } else {
                                            EmptyCameraSlot(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Brief auto-hiding remote hint at the bottom
        AnimatedVisibility(
            visible = showHintBar
