package com.juni7.tunity.ui.screens

import android.Manifest
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.juni7.tunity.R
import com.juni7.tunity.model.InstrumentMode
import com.juni7.tunity.model.TuningStatus
import com.juni7.tunity.ui.components.SemicircularTuningGauge
import com.juni7.tunity.ui.theme.TunityTheme
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    viewModel: TunerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionState = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    val isPermissionGranted = permissionState.status.isGranted
    var menuExpanded by remember { mutableStateOf(false) }

    // Sync permission state with ViewModel and trigger listening when granted
    LaunchedEffect(isPermissionGranted) {
        viewModel.updatePermission(isPermissionGranted)
        if (isPermissionGranted) {
            viewModel.startListening()
        }
    }

    // Lifecycle handler to pause/resume listening on app pause/resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isPermissionGranted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && isPermissionGranted) {
                viewModel.startListening()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.stopListening()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Keep screen on while actively listening / tuning
    val window = LocalActivity.current?.window
    DisposableEffect(window, uiState.isListening) {
        if (uiState.isListening) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (uiState.isListening) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { menuExpanded = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = stringResource(uiState.instrumentMode.nameResId),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.cd_select_instrument),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.instrument_bass_dropdown),
                                        fontWeight = if (uiState.instrumentMode == InstrumentMode.BASS) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.selectInstrumentMode(InstrumentMode.BASS)
                                    menuExpanded = false
                                },
                                leadingIcon = if (uiState.instrumentMode == InstrumentMode.BASS) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else null
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.instrument_guitar_dropdown),
                                        fontWeight = if (uiState.instrumentMode == InstrumentMode.GUITAR) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.selectInstrumentMode(InstrumentMode.GUITAR)
                                    menuExpanded = false
                                },
                                leadingIcon = if (uiState.instrumentMode == InstrumentMode.GUITAR) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                },
                actions = {
                    if (isPermissionGranted) {
                        IconButton(
                            onClick = {
                                if (uiState.isListening) {
                                    viewModel.stopListening()
                                } else {
                                    viewModel.startListening()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (uiState.isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = stringResource(
                                    if (uiState.isListening) R.string.cd_stop_listening else R.string.cd_start_listening
                                ),
                                tint = if (uiState.isListening) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        TunerContent(
            uiState = uiState,
            hasPermission = isPermissionGranted,
            onRequestPermission = { permissionState.launchPermissionRequest() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

@Composable
fun TunerContent(
    uiState: TunerUiState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround
    ) {
        // Permission Card Banner if microphone permission is not granted
        AnimatedVisibility(
            visible = !hasPermission,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.perm_required_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.perm_required_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.grant_permission))
                    }
                }
            }
        }

        // Status Chip Feedback
        val tuningStatus = uiState.tuningStatus
        val statusText = stringResource(tuningStatus.labelResId)
        val (statusColor, statusIcon) = when (tuningStatus) {
            TuningStatus.MIC_PERMISSION_REQUIRED, TuningStatus.LISTENING_STOPPED ->
                Pair(MaterialTheme.colorScheme.surfaceContainerHigh, Icons.Rounded.MicOff)
            TuningStatus.IN_TUNE_HELD, TuningStatus.IN_TUNE ->
                Pair(Color(0xFF4CAF50), Icons.Rounded.CheckCircle)
            TuningStatus.TUNING_HELD, TuningStatus.TUNING ->
                Pair(Color(0xFFFFB74D), Icons.Rounded.Tune)
            TuningStatus.LISTENING ->
                Pair(MaterialTheme.colorScheme.primary, Icons.Rounded.GraphicEq)
        }

        Surface(
            color = statusColor.copy(alpha = 0.15f),
            shape = CircleShape,
            modifier = Modifier.padding(vertical = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = statusColor
                )
            }
        }

        // Target Note & Frequency Section
        val absCents = abs(uiState.centsOffset)
        val isInTune = uiState.isListening && uiState.detectedFrequency > 0f && absCents <= 5.0f

        val noteTextColor by animateColorAsState(
            targetValue = if (isInTune) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface,
            label = "noteTextColor"
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.target_note_header),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = uiState.targetNote,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 60.sp
                    ),
                    color = noteTextColor
                )
                Text(
                    text = stringResource(
                        R.string.target_frequency_format,
                        String.format(Locale.US, "%.2f", uiState.targetFrequency)
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual Semicircular Tuning Gauge
        SemicircularTuningGauge(
            centsOffset = uiState.centsOffset,
            isListening = uiState.isListening && uiState.detectedFrequency > 0f,
            modifier = Modifier.fillMaxWidth()
        )

        // Real-Time Detected Frequency Display
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.detected_pitch_header),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val freqDisplay = if (uiState.isListening && uiState.detectedFrequency > 0f) {
                    stringResource(
                        R.string.detected_pitch_format,
                        String.format(Locale.US, "%.1f", uiState.detectedFrequency)
                    )
                } else {
                    stringResource(R.string.detected_pitch_zero)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.isListening && uiState.isPitchHeld) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_held),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (uiState.isPitchHeld) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = freqDisplay,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (uiState.isPitchHeld) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Dynamic String Selection / Reference Chips (FlowRow grid)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val headerText = when (uiState.instrumentMode) {
                InstrumentMode.BASS -> stringResource(R.string.bass_strings_header)
                InstrumentMode.GUITAR -> stringResource(R.string.guitar_strings_header)
            }
            Text(
                text = headerText,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            val itemsPerRow = if (uiState.instrumentMode == InstrumentMode.GUITAR) 3 else 4
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                uiState.instrumentMode.notes.chunked(itemsPerRow).forEach { rowNotes ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowNotes.forEach { note ->
                            val isCurrentTarget = (uiState.isListening && uiState.detectedFrequency > 0f && uiState.targetNote == note.name)
                            FilterChip(
                                selected = isCurrentTarget,
                                onClick = { /* Auto-detected via audio, chip shows active note reference */ },
                                label = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = note.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", note.frequency),
                                            fontSize = 10.sp
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenInTunePreview() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                detectedFrequency = 41.25f,
                targetNote = "E1",
                targetFrequency = 41.20f,
                centsOffset = 2.1f,
                hasPermission = true,
                isListening = true
            ),
            hasPermission = true,
            onRequestPermission = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenPitchHeldPreview() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                detectedFrequency = 41.20f,
                targetNote = "E1",
                targetFrequency = 41.20f,
                centsOffset = 0.0f,
                hasPermission = true,
                isListening = true,
                isPitchHeld = true
            ),
            hasPermission = true,
            onRequestPermission = {}
        )
    }
}

@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "DefaultPreviewDark"
)
@Composable
fun TunerScreenPitchHeldPreviewDarkMode() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                detectedFrequency = 41.20f,
                targetNote = "E1",
                targetFrequency = 41.20f,
                centsOffset = 0.0f,
                hasPermission = true,
                isListening = true,
                isPitchHeld = true
            ),
            hasPermission = true,
            onRequestPermission = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenTuningPreview() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                detectedFrequency = 40.00f,
                targetNote = "E1",
                targetFrequency = 41.20f,
                centsOffset = -50.8f,
                hasPermission = true,
                isListening = true
            ),
            hasPermission = true,
            onRequestPermission = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenNoPermissionPreview() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                hasPermission = false,
                isListening = false
            ),
            hasPermission = false,
            onRequestPermission = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenGuitarModePreview() {
    TunityTheme {
        TunerContent(
            uiState = TunerUiState(
                instrumentMode = InstrumentMode.GUITAR,
                detectedFrequency = 82.41f,
                targetNote = "E2",
                targetFrequency = 82.41f,
                centsOffset = 0.0f,
                hasPermission = true,
                isListening = true
            ),
            hasPermission = true,
            onRequestPermission = {}
        )
    }
}
