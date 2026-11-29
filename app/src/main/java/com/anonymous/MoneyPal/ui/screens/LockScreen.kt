package com.anonymous.MoneyPal.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.R
import kotlin.math.roundToInt

/**
 * 1:1 port of MoneyPal's app/components/LockScreen.tsx:
 * - Blue gradient background (#2480EA -> #2480EA -> #5ABCE0)
 * - Frosted rounded MoneyPal icon badge
 * - 4 PIN dots with shake animation on wrong PIN
 * - Optional PIN hint revealed after 3 failed attempts
 * - 3x4 circular frosted keypad (1-9, blank, 0, ←)
 */
@Composable
fun LockScreen(
    expectedPin: String,
    pinHint: String,
    t: (String) -> String,
    onUnlock: () -> Unit
) {
    // Prevent hardware back button from bypassing the lock screen
    BackHandler(enabled = true) {}

    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(isError, failedAttempts) {
        if (isError) {
            shakeOffset.snapTo(0f)
            for (delta in listOf(-14f, 14f, -10f, 10f, -4f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(45))
            }
        }
    }

    fun onDigit(digit: String) {
        if (enteredPin.length >= 4) return
        isError = false
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == 4) {
            if (next == expectedPin) {
                failedAttempts = 0
                isError = false
                onUnlock()
            } else {
                isError = true
                failedAttempts += 1
                enteredPin = ""
            }
        }
    }

    fun onDelete() {
        if (enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            isError = false
        }
    }

    val titleText = t("lockscreen.enter_pin").takeUnless { it == "lockscreen.enter_pin" } ?: "Enter PIN"
    val descText = t("lockscreen.enter_pin_desc").takeUnless { it == "lockscreen.enter_pin_desc" }
        ?: "Enter your 4-digit PIN to unlock"
    val errorText = t("lockscreen.incorrect_pin").takeUnless { it == "lockscreen.incorrect_pin" }
        ?: "Incorrect PIN"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2480EA), Color(0xFF2480EA), Color(0xFF5ABCE0))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App icon
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_moneypal_revert),
                    contentDescription = "MoneyPal",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = titleText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = descText,
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 4 PIN dots
            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { idx ->
                    val filled = enteredPin.length > idx
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isError -> Color(0xFFE74C3C).copy(alpha = 0.45f)
                                    filled -> Color.White.copy(alpha = 0.35f)
                                    else -> Color.White.copy(alpha = 0.18f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (filled) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Error + Hint container (fixed height so keypad never jumps)
            Column(
                modifier = Modifier.height(52.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                if (isError) {
                    Text(
                        text = errorText,
                        color = Color(0xFFFFD1CE),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (failedAttempts >= 3 && pinHint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val hintTemplate = t("lockscreen.hint").takeUnless { it == "lockscreen.hint" } ?: "Hint: {{hint}}"
                    Text(
                        text = hintTemplate.replace("{{hint}}", pinHint),
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 3x4 keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "←")
            )
            Column(
                modifier = Modifier.widthIn(max = 290.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (key.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.22f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            )
                                            .clickable {
                                                if (key == "←") onDelete() else onDigit(key)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            fontSize = if (key == "←") 26.sp else 28.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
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
}
