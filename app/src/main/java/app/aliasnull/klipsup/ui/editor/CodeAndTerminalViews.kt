package app.aliasnull.klipsup.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorScreen(
    projectTitle: String,
    code: String,
    onApplyAndBack: (String) -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(code) { mutableStateOf(code) }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("scene_01.js", color = KlipsupColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(projectTitle, color = KlipsupColors.TextSecondary, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
                    }
                },
                actions = {
                    Button(
                        onClick = { onApplyAndBack(draft) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KlipsupColors.AccentCyan,
                            contentColor = KlipsupColors.BgObsidian
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Run on Stage", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KlipsupColors.SurfaceCard)
            )
        }
    ) { padding ->
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            textStyle = TextStyle(
                color = KlipsupColors.TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 20.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = KlipsupColors.BgObsidian,
                unfocusedContainerColor = KlipsupColors.BgObsidian,
                focusedBorderColor = KlipsupColors.BgObsidian,
                unfocusedBorderColor = KlipsupColors.BgObsidian
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    lines: MutableList<String>,
    onBack: () -> Unit
) {
    var command by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun runCommand(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        lines.add("$ $clean")
        command = ""
        if (clean == "clear") {
            lines.clear()
            return
        }
        scope.launch {
            val output = withContext(Dispatchers.IO) {
                runCatching {
                    val process = ProcessBuilder("/system/bin/sh", "-c", clean)
                        .redirectErrorStream(true)
                        .start()
                    val text = process.inputStream.bufferedReader().readText()
                    process.waitFor()
                    text.ifBlank { "(exit ${process.exitValue()})" }
                }.getOrElse { "Error: ${it.message}" }
            }
            lines.add(output.trimEnd())
        }
    }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("KLIPSUP Terminal", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Embedded Android sh · Interconnected", color = KlipsupColors.AccentEmerald, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KlipsupColors.SurfaceCard)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(KlipsupColors.BgObsidian)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(lines) { line ->
                    Text(
                        text = line,
                        color = if (line.startsWith("$ ")) KlipsupColors.AccentCyan else KlipsupColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KlipsupColors.SurfaceCard)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$", color = KlipsupColors.AccentCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    placeholder = { Text("Enter shell command (uname -a, ls, pwd)...", color = KlipsupColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(color = KlipsupColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { runCommand(command) }),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KlipsupColors.BgObsidian,
                        unfocusedContainerColor = KlipsupColors.BgObsidian,
                        focusedBorderColor = KlipsupColors.AccentCyan,
                        unfocusedBorderColor = KlipsupColors.BorderSubtle
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { runCommand(command) }) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run", tint = KlipsupColors.AccentCyan)
                }
            }
        }
    }
}
