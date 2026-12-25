package com.example.infinitenotes.ui.main

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.infinitenotes.theme.InfiniteNotesTheme
import com.example.infinitenotes.ui.canvas.InfiniteCanvas

private val penColors = listOf(
    "Black" to Color.Black,
    "Red" to Color.Red,
    "Blue" to Color.Blue,
    "Green" to Color.Green,
    "Orange" to Color(0xFFFFA500),
)

/** The page fills the screen. The tools float over it. */
@Composable
fun NoteEditorScreen(
    fileName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NoteEditorViewModel = viewModel()
) {
    LaunchedEffect(fileName) { viewModel.open(fileName) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.save() }
    DisposableEffect(fileName) { onDispose { viewModel.close() } }
    DarkStatusBarIcons()

    val strokes by viewModel.strokes.collectAsStateWithLifecycle()
    val penColor by viewModel.penColor.collectAsStateWithLifecycle()
    val penWidth by viewModel.penWidth.collectAsStateWithLifecycle()
    val fingerDrawing by viewModel.allowFingerDrawing.collectAsStateWithLifecycle()

    // The page is always white, so the tools on it are always light.
    InfiniteNotesTheme(darkTheme = false) {
        Box(modifier.fillMaxSize()) {
            InfiniteCanvas(
                strokes = strokes,
                onStrokesChanged = viewModel::updateStrokes,
                currentPenColor = penColor,
                currentPenWidth = penWidth,
                allowFingerDrawing = fingerDrawing,
            )
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
                Floating(Modifier.align(Alignment.TopStart)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Floating(Modifier.align(Alignment.TopEnd)) {
                    MoreMenu(fingerDrawing, viewModel::setAllowFingerDrawing, viewModel::clear)
                }
                Floating(Modifier.align(Alignment.BottomCenter)) {
                    Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        penColors.forEach { (name, color) ->
                            ColorButton(name, color, color == penColor) { viewModel.setPenColor(color) }
                        }
                        ThicknessButton(penColor, penWidth, viewModel::setPenWidth)
                        IconButton(onClick = viewModel::undo, enabled = strokes.isNotEmpty() || viewModel.canUndo) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Floating(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 3.dp) {
        content()
    }
}

@Composable
private fun ColorButton(name: String, color: Color, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 40.dp, height = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = name; selected = isSelected },
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) Box(Modifier.size(32.dp).border(2.dp, color, CircleShape))
        Box(Modifier.size(22.dp).background(color, CircleShape))
    }
}

/** A dot as thick as the pen. Tap it for the slider. */
@Composable
private fun ThicknessButton(color: Color, width: Float, onChange: (Float) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, Modifier.semantics { contentDescription = "Pen thickness" }) {
            Canvas(Modifier.size(28.dp)) {
                drawCircle(Color(0xFFEDEDED))
                drawCircle(color, radius = (2f + width / 30f * 9f).dp.toPx())
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Column(Modifier.width(220.dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.Center) {
                Slider(value = width, onValueChange = onChange, valueRange = 1f..30f)
            }
        }
    }
}

@Composable
private fun MoreMenu(fingerDrawing: Boolean, onFingerDrawing: (Boolean) -> Unit, onClear: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Draw with finger") },
                trailingIcon = { if (fingerDrawing) Icon(Icons.Filled.Check, contentDescription = "On") },
                onClick = { onFingerDrawing(!fingerDrawing); open = false }
            )
            DropdownMenuItem(text = { Text("Clear page") }, onClick = { onClear(); open = false })
        }
    }
}

/** Dark clock and battery icons while the white page is behind them. */
@Composable
private fun DarkStatusBarIcons() {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = true
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}
