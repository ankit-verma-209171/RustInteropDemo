package com.codeitsolo.rustiteropdemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeitsolo.rustiteropdemo.ui.theme.BgDark
import com.codeitsolo.rustiteropdemo.ui.theme.CardBorder
import com.codeitsolo.rustiteropdemo.ui.theme.GreenSuccess
import com.codeitsolo.rustiteropdemo.ui.theme.KotlinPurple
import com.codeitsolo.rustiteropdemo.ui.theme.RustIteropDemoTheme
import com.codeitsolo.rustiteropdemo.ui.theme.RustOrange
import com.codeitsolo.rustiteropdemo.ui.theme.SurfaceDark
import com.codeitsolo.rustiteropdemo.ui.theme.TextMuted
import com.codeitsolo.rustiteropdemo.ui.theme.TextPrimary
import com.codeitsolo.rustiteropdemo.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RustIteropDemoTheme(dynamicColor = false) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = BgDark
                ) { innerPadding ->
                    BenchmarkScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// ── State ────────────────────────────────────────────────────────────────────

private enum class BenchmarkState {
    IDLE,
    RUNNING,
    FINISHED
}

private data class BenchmarkResult(
    val jvmTimeMs: Long? = null,
    val rustTimeMs: Long? = null,
    val jvmFinished: Boolean = false,
    val rustFinished: Boolean = false,
)

// ── JVM count function (suspend, runs on Default dispatcher) ────────────────

/** @Volatile prevents JIT from optimizing the counter to a register-only loop after warmup */
@Volatile
private var jvmCounter = 0L

private suspend fun jvmCountToBillion(): Long = withContext(Dispatchers.Default) {
    val start = System.nanoTime()
    jvmCounter = 0L
    val target = 1_000_000_000L
    while (jvmCounter < target) {
        jvmCounter++
    }
    val elapsed = System.nanoTime() - start
    elapsed / 1_000_000 // convert to ms
}

// ── Rust count function (suspend, runs on IO dispatcher for JNI) ────────────

private suspend fun rustCountToBillion(): Long = withContext(Dispatchers.Default) {
    RustBridge.countToBillion()
}

// ── Main Benchmark Screen ───────────────────────────────────────────────────

@Composable
fun BenchmarkScreen(modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(BenchmarkState.IDLE) }
    var result by remember { mutableStateOf(BenchmarkResult()) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))

        // Title
        Text(
            text = "⚡",
            fontSize = 40.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "JVM vs Rust",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
        )
        Text(
            text = "Count to 1 Billion",
            color = TextSecondary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Who finishes first?",
            color = TextMuted,
            fontSize = 14.sp,
        )

        Spacer(Modifier.height(32.dp))

        // ── Race Cards ──────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth().height(intrinsicSize = IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kotlin/JVM card
            RaceCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                title = "Kotlin",
                subtitle = "JVM",
                emoji = "☕",
                accentColor = KotlinPurple,
                isRunning = state == BenchmarkState.RUNNING && !result.jvmFinished,
                timeMs = result.jvmTimeMs,
                isWinner = result.jvmFinished && result.rustFinished &&
                        (result.jvmTimeMs ?: Long.MAX_VALUE) < (result.rustTimeMs ?: Long.MAX_VALUE),
                isFinished = result.jvmFinished,
            )

            // Rust card
            RaceCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                title = "Rust",
                subtitle = "Native",
                emoji = "🦀",
                accentColor = RustOrange,
                isRunning = state == BenchmarkState.RUNNING && !result.rustFinished,
                timeMs = result.rustTimeMs,
                isWinner = result.jvmFinished && result.rustFinished &&
                        (result.rustTimeMs ?: Long.MAX_VALUE) < (result.jvmTimeMs ?: Long.MAX_VALUE),
                isFinished = result.rustFinished,
            )
        }

        Spacer(Modifier.height(24.dp))

        // ── Speedup Result ──────────────────────────────────────────────
        AnimatedVisibility(
            visible = result.jvmFinished && result.rustFinished,
            enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 },
        ) {
            val jvm = (result.jvmTimeMs ?: 1).coerceAtLeast(1)
            val rust = (result.rustTimeMs ?: 1).coerceAtLeast(1)
            val speedup = jvm.toFloat() / rust.toFloat()
            val winner = if (jvm < rust) "Kotlin/JVM" else "Rust"
            val winnerEmoji = if (jvm < rust) "☕" else "🦀"
            val winnerColor = if (jvm < rust) KotlinPurple else RustOrange

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "🏆 Result",
                        color = GreenSuccess,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$winnerEmoji $winner wins!",
                        color = winnerColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "%.1f× faster".format(if (speedup >= 1f) speedup else 1f / speedup),
                        color = TextSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // ── Start Button ────────────────────────────────────────────────
        Button(
            onClick = {
                state = BenchmarkState.RUNNING
                result = BenchmarkResult()

                // Launch both concurrently
                scope.launch {
                    val jvmDeferred = async { jvmCountToBillion() }
                    val rustDeferred = async { rustCountToBillion() }

                    // Whichever finishes first updates immediately
                    launch {
                        val jvmTime = jvmDeferred.await()
                        result = result.copy(jvmTimeMs = jvmTime, jvmFinished = true)
                        if (result.rustFinished) state = BenchmarkState.FINISHED
                    }
                    launch {
                        val rustTime = rustDeferred.await()
                        result = result.copy(rustTimeMs = rustTime, rustFinished = true)
                        if (result.jvmFinished) state = BenchmarkState.FINISHED
                    }
                }
            },
            enabled = state != BenchmarkState.RUNNING,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF238636),
                disabledContainerColor = Color(0xFF1A3A2A),
            ),
        ) {
            Text(
                text = when (state) {
                    BenchmarkState.IDLE -> "🏁  Start Race"
                    BenchmarkState.RUNNING -> "⏳  Racing..."
                    BenchmarkState.FINISHED -> "🔄  Race Again"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (state == BenchmarkState.RUNNING) TextMuted else Color.White,
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

// ── Individual Race Card ────────────────────────────────────────────────────

@Composable
private fun RaceCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    emoji: String,
    accentColor: Color,
    isRunning: Boolean,
    timeMs: Long?,
    isWinner: Boolean,
    isFinished: Boolean,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    val borderColor = when {
        isWinner -> GreenSuccess
        isFinished -> accentColor.copy(alpha = 0.6f)
        isRunning -> accentColor.copy(alpha = pulseAlpha)
        else -> CardBorder
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isWinner) 2.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Emoji with gradient glow
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.2f),
                                Color.Transparent,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = emoji, fontSize = 28.sp)
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(16.dp))

            // Status / Result area
            when {
                isFinished && timeMs != null -> {
                    // Show result
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isWinner) {
                            Text(
                                text = "🏆",
                                fontSize = 20.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Spacer(modifier = Modifier
                            .weight(1f))
                        Text(
                            text = formatTime(timeMs),
                            color = if (isWinner) GreenSuccess else TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (timeMs >= 1000) "seconds" else "ms",
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }

                isRunning -> {
                    // Show spinner
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = accentColor,
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Counting...",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }

                else -> {
                    // Idle
                    Text(
                        text = "Ready",
                        color = TextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "—",
                        color = TextMuted,
                        fontSize = 24.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

/** Format time: show seconds with decimals if >= 1s, otherwise just ms */
private fun formatTime(ms: Long): String {
    return if (ms >= 1000) {
        "%.2fs".format(ms / 1000.0)
    } else {
        "${ms}ms"
    }
}
