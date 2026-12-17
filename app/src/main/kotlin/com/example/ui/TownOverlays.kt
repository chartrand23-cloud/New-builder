package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.FloatUi
import com.example.ui.theme.TownColors
import kotlin.math.roundToInt

@Composable
fun FloatingLabelsLayer(floats: List<FloatUi>) {
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        for (f in floats) {
            val offsetX = with(density) { (f.xPx - 48.dp.toPx()).roundToInt() }
            val offsetY = with(density) { (f.yPx - 12.dp.toPx()).roundToInt() }
            Text(
                text = f.text,
                color = Color(f.colorArgb),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    shadow = Shadow(color = Color(0xC0000000), offset = Offset(0f, 2f), blurRadius = 4f)
                ),
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .alpha(f.alpha)
            )
        }
    }
}

@Composable
fun ToastBanner(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && message.isNotBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xEB201409),
            border = BorderStroke(1.dp, TownColors.GoldAccent),
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFEEC4),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun StartOverlay(
    visible: Boolean,
    startedOnce: Boolean,
    onPlayClick: () -> Unit
) {
    if (!visible) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0x33181006), Color(0x73181006))
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 430.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, Color(0xFFC99B4A)),
            shadowElevation = 18.dp,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(TownColors.OverlayCardTop, TownColors.OverlayCardBottom)
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = TownColors.GoldLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.town_tagline).uppercase(),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = TownColors.GoldAccent,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                val bullets = listOf(
                    listOf(
                        "Tap a villager" to true,
                        ", then tap a " to false,
                        "tree, rock or berry bush" to true,
                        " — they'll gather and carry it home." to false
                    ),
                    listOf(
                        "Push " to false,
                        "Build" to true,
                        " to place buildings — " to false,
                        "Row Houses" to true,
                        " snap side by side in neat rows to save space." to false
                    ),
                    listOf(
                        "Push " to false,
                        "Research" to true,
                        " for technology upgrades: faster gathering, bigger carries, and new buildings as your town grows." to false
                    ),
                    listOf(
                        "Drag" to true,
                        " to pull the map around — the land follows your finger. " to false,
                        "Pinch" to true,
                        " to zoom, " to false,
                        "twist two fingers" to true,
                        " (or tap ⟲ ⟳) to rotate the map. The valley is big, so explore!" to false
                    ),
                    listOf(
                        "Follow the " to false,
                        "goals" to true,
                        " to grow your hamlet into a grand town. No war, just building." to false
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    bullets.forEach { segments ->
                        Text(
                            text = buildAnnotatedString {
                                append("•  ")
                                segments.forEach { (chunk, bold) ->
                                    if (bold) {
                                        withStyle(SpanStyle(color = TownColors.GoldBorderBright, fontWeight = FontWeight.Bold)) {
                                            append(chunk)
                                        }
                                    } else {
                                        append(chunk)
                                    }
                                }
                            },
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = TownColors.ParchmentBody
                        )
                    }
                }

                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TownColors.GreenConfirmTop,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, TownColors.GoldBorderBright),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("play_button")
                ) {
                    Text(
                        text = if (startedOnce) "▶ Back to town" else stringResource(R.string.btn_start_building),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Your town lives while this app is open.",
                    fontSize = 12.sp,
                    color = TownColors.FootMuted
                )
            }
        }
    }
}

@Composable
fun WinOverlay(
    visible: Boolean,
    winText: String,
    onKeepBuilding: () -> Unit
) {
    if (!visible) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0x33181006), Color(0x73181006))
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 430.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, Color(0xFFC99B4A)),
            shadowElevation = 18.dp,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(TownColors.OverlayCardTop, TownColors.OverlayCardBottom)
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.win_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = TownColors.GoldLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.win_tag).uppercase(),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = TownColors.GoldAccent,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )
                Text(
                    text = winText,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = TownColors.ParchmentBody,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Button(
                    onClick = onKeepBuilding,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TownColors.GreenConfirmTop,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, TownColors.GoldBorderBright),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("keep_building_button")
                ) {
                    Text(
                        text = stringResource(R.string.btn_keep_building),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
