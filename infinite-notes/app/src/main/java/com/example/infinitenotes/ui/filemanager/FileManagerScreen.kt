package com.example.infinitenotes.ui.filemanager

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.infinitenotes.data.NoteInfo
import com.example.infinitenotes.data.Stroke
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(
    onNoteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FileManagerViewModel = viewModel()
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadNotesList() }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Notes") }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNoteClick("Note_${UUID.randomUUID().toString().take(6)}") },
                containerColor = MaterialTheme.colorScheme.primary,
            ) { Icon(Icons.Filled.Add, contentDescription = "New note") }
        }
    ) { padding ->
        val list = notes
        if (list != null && list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Tap + to start a note", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(list.orEmpty(), key = { it.name }) { note ->
                    NoteCard(note, viewModel::strokesOf) { onNoteClick(note.name) }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(note: NoteInfo, load: suspend (NoteInfo) -> List<Stroke>, onClick: () -> Unit) {
    val strokes by produceState(emptyList<Stroke>(), note) { value = load(note) }
    val now = System.currentTimeMillis()
    val edited = if (now - note.editedAt < DateUtils.MINUTE_IN_MILLIS) "Just now"
    else DateUtils.getRelativeTimeSpanString(note.editedAt, now, DateUtils.MINUTE_IN_MILLIS).toString()
    Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = "Open note", onClick = onClick)) {
        Surface(Modifier.fillMaxWidth().aspectRatio(0.85f), shape = RoundedCornerShape(14.dp), color = Color.White, shadowElevation = 1.dp) {
            Preview(strokes, Modifier.fillMaxSize().padding(14.dp))
        }
        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            note.title?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium) }
            Text(edited, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The whole note, scaled to fit. */
@Composable
private fun Preview(strokes: List<Stroke>, modifier: Modifier) {
    val drawn = strokes.filter { it.points.isNotEmpty() }
    Canvas(modifier) {
        if (drawn.isEmpty()) return@Canvas
        val left = drawn.minOf { it.bounds[0] }
        val top = drawn.minOf { it.bounds[1] }
        val wide = drawn.maxOf { it.bounds[2] } - left
        val high = drawn.maxOf { it.bounds[3] } - top
        val fit = minOf(size.width / wide, size.height / high, 1f)
        val start = Offset((size.width - wide * fit) / 2f, (size.height - high * fit) / 2f)
        drawn.forEach { stroke ->
            val color = Color(stroke.color.toULong())
            val thick = (stroke.width * fit).coerceAtLeast(1.5f)
            fun at(i: Int) = Offset((stroke.points[i].x - left) * fit, (stroke.points[i].y - top) * fit) + start
            if (stroke.points.size == 1) drawCircle(color, thick / 2f, at(0))
            for (i in 1 until stroke.points.size) drawLine(color, at(i - 1), at(i), thick, StrokeCap.Round)
        }
    }
}
