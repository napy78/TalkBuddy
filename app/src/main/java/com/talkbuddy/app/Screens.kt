package com.talkbuddy.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

// ───────────────────────── HOME ─────────────────────────

@Composable
fun HomeScreen(vm: AppViewModel, pad: PaddingValues) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp, pad.calculateTopPadding() + 8.dp, 16.dp, pad.calculateBottomPadding() + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding()
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("Ciao 👋", fontSize = 15.sp, color = Muted)
                Text("Parliamo inglese!", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text("Livello ${vm.settings.level} · ${vm.scores.size} risposte analizzate", color = Muted, fontSize = 13.sp)
            }
        }
        item(span = { GridItemSpan(2) }) { Hero { vm.startSession(FREE_TALK) } }
        item(span = { GridItemSpan(2) }) {
            Text("Scegli uno scenario", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        items(TOPICS) { t -> TopicCard(t) { vm.startSession(t) } }
    }
}

@Composable
private fun Hero(onClick: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "hero")
    val pulse by inf.animateFloat(1f, 1.18f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Violet, Color(0xFF4F46E5), Cyan)))
            .clickable(onClick = onClick).padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Conversazione libera", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("Parla a voce con Alex, il tuo tutor AI. Correzioni e punteggio in tempo reale.", fontSize = 13.sp, color = Color(0xE6FFFFFF))
                Spacer(Modifier.height(14.dp))
                Box(Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Inizia ora", color = Color(0xFF3B2BB5), fontWeight = FontWeight.Bold)
                }
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                Box(Modifier.size(96.dp).scale(pulse).alpha(0.25f).clip(CircleShape).background(Color.White))
                Box(Modifier.size(66.dp).clip(CircleShape).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Mic, null, Modifier.size(34.dp), tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TopicCard(t: Topic, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(t.c1, t.c2)))
            .clickable(onClick = onClick).padding(14.dp)
    ) {
        Text(t.emoji, fontSize = 34.sp, modifier = Modifier.align(Alignment.TopStart))
        Text(t.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.align(Alignment.BottomStart))
    }
}

// ───────────────────────── CHAT ─────────────────────────

@Composable
fun ChatScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.toggleMic() else vm.error = "Permesso microfono negato."
    }
    fun onMic() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.toggleMic()
        else launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
    val list = rememberLazyListState()
    LaunchedEffect(vm.messages.size, vm.loading) {
        val n = vm.messages.size + if (vm.loading) 1 else 0
        if (n > 0) list.animateScrollToItem(n - 1)
    }
    var text by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.endSession() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Indietro") }
            Column(Modifier.weight(1f)) {
                Text("${vm.topic.emoji} ${vm.topic.title}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    when { vm.speaking -> "Alex sta parlando…"; vm.loading -> "Alex sta pensando…"; vm.listening -> "Ti ascolto…"; else -> "Livello ${vm.settings.level}" },
                    color = Cyan, fontSize = 12.sp
                )
            }
            IconToggleButton(
                checked = vm.settings.handsFree,
                onCheckedChange = { vm.updateSettings(vm.settings.copy(handsFree = it)) }
            ) {
                Icon(Icons.Default.RecordVoiceOver, "Mani libere", tint = if (vm.settings.handsFree) Cyan else Muted)
            }
        }

        LazyColumn(
            state = list, modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(vm.messages, key = { _, m -> m.id }) { _, m ->
                if (m.fromUser) UserBubble(m) else TutorBubble(m) { vm.replay(m) }
            }
            if (vm.loading) item { TypingDots() }
        }

        vm.error?.let { e ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Color(0x33F87171)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(e, color = Bad, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (vm.messages.isEmpty() || vm.messages.last().fromUser) {
                    TextButton(onClick = { vm.retry() }) { Text("Riprova") }
                }
            }
        }

        if (vm.partial.isNotBlank()) {
            Text("“${vm.partial}”", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        }

        MicOrb(vm.listening, vm.micLevel, vm.speaking, onClick = ::onMic)

        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("…oppure scrivi in inglese") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { vm.send(text); text = "" })
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { vm.send(text); text = "" }, enabled = text.isNotBlank() && !vm.loading) {
                Icon(Icons.AutoMirrored.Filled.Send, "Invia")
            }
        }
    }
}

@Composable
private fun MicOrb(listening: Boolean, level: Float, speaking: Boolean, onClick: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "orb")
    val breathe by inf.animateFloat(0.96f, 1.06f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    val lvl by animateFloatAsState(level, tween(120), label = "lvl")
    Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
        val ring = if (listening) 1f + lvl * 0.9f else breathe
        Box(Modifier.size(104.dp).scale(ring).alpha(if (listening) 0.22f else 0.10f).clip(CircleShape).background(if (listening) Pink else Violet))
        Box(Modifier.size(88.dp).scale(if (listening) 1f + lvl * 0.45f else 1f).alpha(0.30f).clip(CircleShape).background(if (listening) Pink else Cyan))
        Box(
            Modifier.size(70.dp).clip(CircleShape)
                .background(if (listening) Brush.linearGradient(listOf(Pink, Color(0xFFFF8A5C))) else accentBrush)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (listening) Icons.Default.Stop else Icons.Default.Mic, "Microfono", Modifier.size(32.dp), tint = Color.White)
        }
        if (speaking) Icon(Icons.Default.GraphicEq, null, tint = Cyan, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp).size(28.dp))
    }
}

@Composable
private fun TypingDots() {
    val inf = rememberInfiniteTransition(label = "dots")
    Row(
        Modifier.clip(RoundedCornerShape(18.dp)).background(Panel).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(3) { i ->
            val a by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 160), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(Cyan))
        }
    }
}

@Composable
private fun TutorBubble(m: ChatMsg, onReplay: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.Top) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(accentBrush), contentAlignment = Alignment.Center) { Text("A", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(8.dp))
        Column(
            Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp)).background(Panel).padding(14.dp)
        ) {
            Text(m.text, fontSize = 16.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(6.dp))
            Icon(Icons.Default.VolumeUp, "Riascolta", tint = Cyan, modifier = Modifier.size(20.dp).clickable(onClick = onReplay))
        }
    }
}

@Composable
private fun UserBubble(m: ChatMsg) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Column(
            Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(20.dp, 4.dp, 20.dp, 20.dp))
                .background(Brush.linearGradient(listOf(Violet, Color(0xFF5B3FE0)))).padding(14.dp)
        ) {
            Text(m.text, fontSize = 16.sp, lineHeight = 22.sp)
            m.score?.let { s ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { s / 100f }, color = scoreColor(s), trackColor = Color(0x33FFFFFF),
                        modifier = Modifier.width(110.dp).height(6.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("$s", fontWeight = FontWeight.Bold, color = scoreColor(s), fontSize = 14.sp)
                }
            }
        }
        if (m.corrections.isNotEmpty() || m.tip != null) {
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(16.dp)).background(PanelHi).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                m.corrections.forEach { c ->
                    Column {
                        Text(c.original, color = Bad, textDecoration = TextDecoration.LineThrough, fontSize = 14.sp)
                        Text("✓ ${c.better}", color = Good, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        if (c.why.isNotBlank()) Text(c.why, color = Muted, fontSize = 12.sp)
                    }
                }
                m.tip?.let { Text("💡 $it", color = Warn, fontSize = 13.sp) }
            }
        }
    }
}

// ───────────────────────── PROGRESSI ─────────────────────────

@Composable
fun ProgressScreen(vm: AppViewModel, pad: PaddingValues) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(16.dp, pad.calculateTopPadding() + 8.dp, 16.dp, pad.calculateBottomPadding() + 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("I tuoi progressi", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        val avg = if (vm.scores.isEmpty()) 0 else vm.scores.map { it.score }.average().toInt()
        val best = vm.scores.maxOfOrNull { it.score } ?: 0
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Media", "$avg", Violet, Modifier.weight(1f))
            Stat("Record", "$best", Good, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Sessioni", "${vm.sessionCount}", Cyan, Modifier.weight(1f))
            Stat("Correzioni", "${vm.correctionCount}", Pink, Modifier.weight(1f))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Panel).padding(16.dp)) {
            Text("Punteggio nel tempo", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            ScoreChart(vm.scores)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.35f), Panel))).padding(16.dp)
    ) {
        Text(value, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, color = Muted, fontSize = 13.sp)
    }
}

// ───────────────────────── IMPOSTAZIONI ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, pad: PaddingValues) {
    val s = vm.settings
    var show by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(16.dp, pad.calculateTopPadding() + 8.dp, 16.dp, pad.calculateBottomPadding() + 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Impostazioni", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)

        Section("Servizio AI") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = s.provider == "gemini", onClick = { vm.updateSettings(s.copy(provider = "gemini")) }, label = { Text("Gemini (gratis)") })
                FilterChip(selected = s.provider == "claude", onClick = { vm.updateSettings(s.copy(provider = "claude")) }, label = { Text("Claude") })
            }
        }
        val gem = s.provider == "gemini"
        Section(if (gem) "API key Google Gemini" else "API key Anthropic") {
            OutlinedTextField(
                value = if (gem) s.geminiKey else s.apiKey,
                onValueChange = {
                    val k = it.trim()
                    vm.updateSettings(if (gem) s.copy(geminiKey = k) else s.copy(apiKey = k))
                },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (gem) "AIza…" else "sk-ant-…") },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                    }
                }
            )
            Text(
                if (gem) "Gratis su aistudio.google.com/apikey. Salvata solo su questo dispositivo."
                else "Da console.anthropic.com. Salvata solo su questo dispositivo.",
                color = Muted, fontSize = 12.sp
            )
        }
        Section("Livello di inglese") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LEVELS.forEach { l ->
                    FilterChip(selected = s.level == l, onClick = { vm.updateSettings(s.copy(level = l)) }, label = { Text(l) })
                }
            }
        }
        Section("Modello AI") {
            if (gem) {
                OutlinedTextField(
                    value = s.geminiModel, onValueChange = { vm.updateSettings(s.copy(geminiModel = it.trim())) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text("ID modello") }
                )
                Text("Se Google ritira il modello, scrivi qui quello nuovo.", color = Muted, fontSize = 12.sp)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (gem) GEMINI_MODELS.forEach { (id, label) ->
                    FilterChip(selected = s.geminiModel == id, onClick = { vm.updateSettings(s.copy(geminiModel = id)) }, label = { Text(label) })
                } else MODELS.forEach { (id, label) ->
                    FilterChip(selected = s.model == id, onClick = { vm.updateSettings(s.copy(model = id)) }, label = { Text(label) })
                }
            }
        }
        Section("Velocita' voce di Alex: ${"%.2f".format(s.speed)}x") {
            Slider(value = s.speed, onValueChange = { vm.updateSettings(s.copy(speed = it)) }, valueRange = 0.6f..1.3f)
        }
        Section("Preferenze") {
            SwitchRow("Conversazione a mani libere", "Dopo che Alex parla, il microfono si riapre da solo", s.handsFree) {
                vm.updateSettings(s.copy(handsFree = it))
            }
            SwitchRow("Spiegazioni in italiano", "Altrimenti le correzioni sono in inglese", s.explainInItalian) {
                vm.updateSettings(s.copy(explainInItalian = it))
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        content()
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            Text(sub, color = Muted, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
