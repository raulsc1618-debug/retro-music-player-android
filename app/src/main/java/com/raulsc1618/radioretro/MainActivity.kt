package com.raulsc1618.radioretro

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Ink = Color(0xFF25241F)
private val Paper = Color(0xFFF2E8D2)
private val Case = Color(0xFFB75635)
private val Screen = Color(0xFF263B34)
private val Glow = Color(0xFFE7C77A)
private val Muted = Color(0xFF817965)

private data class Station(val name: String, val genre: String, val stream: String)

private val stations = listOf(
    Station("Groove Salad", "DOWNTEMPO  ·  SOMA FM", "https://ice1.somafm.com/groovesalad-128-mp3"),
    Station("Drone Zone", "AMBIENT  ·  SOMA FM", "https://ice1.somafm.com/dronezone-128-mp3"),
    Station("Radio Paradise", "MIX  ·  RADIO PARADISE", "https://stream.radioparadise.com/aac-128")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(37, 36, 31)
        window.navigationBarColor = android.graphics.Color.rgb(37, 36, 31)
        setContent { RetroRadioApp() }
    }
}

@Composable
private fun RetroRadioApp() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("RADIO") }
    var title by remember { mutableStateOf("Sintoniza tu día") }
    var subtitle by remember { mutableStateOf("ELIGE UNA EMISORA") }
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var duration by remember { mutableIntStateOf(0) }
    var position by remember { mutableIntStateOf(0) }
    var selectedStation by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var dragPosition by remember { mutableFloatStateOf(0f) }

    fun stopPlayer() {
        mediaPlayer?.let { player ->
            player.setOnPreparedListener(null)
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.release()
        }
        mediaPlayer = null
        playing = false
        loading = false
    }

    fun playSource(uri: Uri, displayTitle: String, displaySubtitle: String, isRadio: Boolean) {
        stopPlayer()
        errorMessage = null
        title = displayTitle
        subtitle = displaySubtitle
        duration = 0
        position = 0
        loading = true

        val player = MediaPlayer()
        mediaPlayer = player
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        player.setOnPreparedListener {
            loading = false
            it.start()
            playing = true
            duration = if (isRadio) 0 else it.duration.coerceAtLeast(0)
        }
        player.setOnCompletionListener {
            playing = false
            position = 0
        }
        player.setOnErrorListener { failedPlayer, _, _ ->
            failedPlayer.release()
            if (mediaPlayer === failedPlayer) mediaPlayer = null
            loading = false
            playing = false
            errorMessage = "No se pudo reproducir. Comprueba la conexión o el archivo."
            true
        }
        try {
            player.setDataSource(context, uri)
            player.prepareAsync()
        } catch (_: Exception) {
            player.release()
            mediaPlayer = null
            loading = false
            errorMessage = "No se pudo abrir el audio seleccionado."
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            playSource(it, it.lastPathSegment?.substringAfterLast('/') ?: "Tu música", "ARCHIVO LOCAL", false)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPlayer() }
    }

    LaunchedEffect(playing, mediaPlayer) {
        while (playing) {
            mediaPlayer?.let { player ->
                if (player.isPlaying && duration > 0) position = player.currentPosition.coerceAtLeast(0)
            }
            delay(500)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink)
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FM  ·  1978", color = Glow, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("●  ESTÉREO", color = Color(0xFF91AA83), fontSize = 10.sp, letterSpacing = 1.sp)
                }

                Spacer(Modifier.height(18.dp))
                RadioCabinet(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    title = title,
                    subtitle = subtitle,
                    playing = playing,
                    loading = loading
                )
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeButton("EMISORAS", mode == "RADIO", Modifier.weight(1f)) { mode = "RADIO" }
                    ModeButton("MI MÚSICA", mode == "MUSIC", Modifier.weight(1f)) { mode = "MUSIC" }
                }

                Spacer(Modifier.height(12.dp))
                if (mode == "RADIO") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        stations.forEachIndexed { index, station ->
                            StationRow(
                                station = station,
                                selected = selectedStation == index && subtitle == station.genre,
                                onClick = {
                                    selectedStation = index
                                    playSource(Uri.parse(station.stream), station.name, station.genre, true)
                                }
                            )
                        }
                    }
                } else {
                    ActionPanel(
                        text = "ABRIR ARCHIVO DE AUDIO",
                        helper = "Elige música guardada en tu teléfono",
                        onClick = { picker.launch(arrayOf("audio/*")) }
                    )
                }

                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = Color(0xFFFFB4A7), fontSize = 12.sp, textAlign = TextAlign.Center)
                }

                Spacer(Modifier.height(14.dp))
                if (duration > 0) {
                    Slider(
                        value = (if (dragPosition > 0f) dragPosition else position.toFloat()).coerceIn(0f, duration.toFloat()),
                        onValueChange = { dragPosition = it },
                        onValueChangeFinished = {
                            mediaPlayer?.seekTo(dragPosition.toInt())
                            position = dragPosition.toInt()
                            dragPosition = 0f
                        },
                        valueRange = 0f..duration.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(position), color = Muted, fontSize = 10.sp)
                        Text(formatTime(duration), color = Muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                TransportControls(
                    playing = playing,
                    loading = loading,
                    onPrevious = {
                        if (mode == "RADIO") {
                            selectedStation = (selectedStation - 1 + stations.size) % stations.size
                            val station = stations[selectedStation]
                            playSource(Uri.parse(station.stream), station.name, station.genre, true)
                        } else {
                            mediaPlayer?.seekTo(0)
                        }
                    },
                    onToggle = {
                        val player = mediaPlayer
                        if (player == null && mode == "RADIO") {
                            val station = stations[selectedStation]
                            playSource(Uri.parse(station.stream), station.name, station.genre, true)
                        } else if (player != null) {
                            if (playing) {
                                player.pause()
                                playing = false
                            } else {
                                player.start()
                                playing = true
                            }
                        }
                    },
                    onNext = {
                        if (mode == "RADIO") {
                            selectedStation = (selectedStation + 1) % stations.size
                            val station = stations[selectedStation]
                            playSource(Uri.parse(station.stream), station.name, station.genre, true)
                        } else {
                            mediaPlayer?.let { it.seekTo(0); it.start(); playing = true }
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Text("HECHO PARA ESCUCHAR DESPACIO", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
            }
        }
    }
}

@Composable
private fun RadioCabinet(
    modifier: Modifier,
    title: String,
    subtitle: String,
    playing: Boolean,
    loading: Boolean
) {
    Column(
        modifier = modifier
            .background(Case, RoundedCornerShape(28.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("RADIO RETRO", color = Paper, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("◉  ANALOG", color = Paper.copy(alpha = 0.8f), fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(Screen, RoundedCornerShape(15.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("FM  88  92  96  100  104", color = Glow.copy(alpha = 0.6f), fontSize = 9.sp)
                Text(if (playing) "ON AIR" else "READY", color = if (playing) Glow else Color(0xFF91AA83), fontSize = 9.sp, letterSpacing = 1.sp)
            }
            RecordArt(playing = playing, modifier = Modifier.size(112.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (loading) "Sintonizando…" else title,
                    color = Glow,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Color(0xFFB5C4A0), fontSize = 9.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("VOL", color = Paper, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            Canvas(Modifier.weight(1f).height(16.dp)) {
                drawLine(Paper.copy(alpha = 0.6f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.dp.toPx())
                for (i in 0..28) {
                    val x = size.width * i / 28
                    val h = if (i % 4 == 0) 10.dp.toPx() else 5.dp.toPx()
                    drawLine(Paper.copy(alpha = 0.8f), Offset(x, size.height / 2 - h / 2), Offset(x, size.height / 2 + h / 2), 1.dp.toPx())
                }
                drawCircle(Glow, radius = 6.dp.toPx(), center = Offset(size.width * 0.72f, size.height / 2))
            }
            Spacer(Modifier.width(10.dp))
            Text("MAX", color = Paper, fontSize = 9.sp)
        }
    }
}

@Composable
private fun RecordArt(playing: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2
        drawCircle(Color(0xFF171816), radius, center)
        for (i in 1..5) {
            drawCircle(Color(0xFF44453F), radius * (i / 6f), center, style = Stroke(width = 1.dp.toPx()))
        }
        drawCircle(Color(0xFFB75635), radius * 0.34f, center)
        drawCircle(Glow, radius * 0.08f, center)
        if (playing) {
            drawArc(
                color = Glow.copy(alpha = 0.7f),
                startAngle = -40f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - radius + 3.dp.toPx(), center.y - radius + 3.dp.toPx()),
                size = androidx.compose.ui.geometry.Size((radius - 3.dp.toPx()) * 2, (radius - 3.dp.toPx()) * 2),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun ModeButton(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(if (selected) Glow else Color(0xFF3B3932), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) Ink else Paper, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun StationRow(station: Station, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(if (selected) Color(0xFF4A493E) else Color(0xFF30302B), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).background(if (selected) Case else Color(0xFF4A493E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(if (selected) "♫" else "♪", color = Glow, fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(station.name, color = Paper, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(station.genre, color = Muted, fontSize = 8.sp, letterSpacing = 0.8.sp)
        }
        Text(if (selected) "●" else "▶", color = if (selected) Glow else Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ActionPanel(text: String, helper: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(Color(0xFF30302B), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("＋", color = Glow, fontSize = 26.sp)
        Spacer(Modifier.height(4.dp))
        Text(text, color = Paper, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(helper, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun TransportControls(
    playing: Boolean,
    loading: Boolean,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransportButton("◀|", onClick = onPrevious, size = 42)
        Spacer(Modifier.width(20.dp))
        Box(
            modifier = Modifier.size(62.dp).background(Glow, CircleShape).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            Text(if (loading) "…" else if (playing) "Ⅱ" else "▶", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(20.dp))
        TransportButton("|▶", onClick = onNext, size = 42)
    }
}

@Composable
private fun TransportButton(label: String, onClick: () -> Unit, size: Int) {
    Box(
        modifier = Modifier.size(size.dp).background(Color(0xFF3B3932), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Paper, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
