package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BuildCardUi
import com.example.game.BuildingType
import com.example.game.GameCatalog
import com.example.game.GoalProgress
import com.example.game.HudUiState
import com.example.game.MinimapSnapshot
import com.example.game.SelectionPanelUi
import com.example.game.TechCardUi
import com.example.ui.theme.TownColors

@Composable
fun TopResourceBar(
    hud: HudUiState,
    compactWidth: Boolean,
    onToggleSound: () -> Unit,
    onHelpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xEB2B1C0E),
                        Color(0xC72B1C0E),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compactWidth) 4.dp else 6.dp)
    ) {
        ResourcePill(
            label = stringResource(R.string.res_wood),
            value = hud.wood.toString(),
            bumpTick = hud.woodBumpTick,
            compact = compactWidth,
            icon = { WoodIcon(if (compactWidth) 17.dp else 20.dp) }
        )
        ResourcePill(
            label = stringResource(R.string.res_stone),
            value = hud.stone.toString(),
            bumpTick = hud.stoneBumpTick,
            compact = compactWidth,
            icon = { StoneIcon(if (compactWidth) 17.dp else 20.dp) }
        )
        ResourcePill(
            label = stringResource(R.string.res_food),
            value = hud.food.toString(),
            bumpTick = hud.foodBumpTick,
            compact = compactWidth,
            icon = { FoodIcon(if (compactWidth) 17.dp else 20.dp) }
        )
        ResourcePill(
            label = stringResource(R.string.res_people),
            value = "${hud.pop}/${hud.popCap}",
            bumpTick = hud.popBumpTick,
            compact = compactWidth,
            icon = { PeopleIcon(if (compactWidth) 17.dp else 20.dp) }
        )

        if (!compactWidth) {
            Spacer(modifier = Modifier.weight(1f))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Text(
                    text = hud.townTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TownColors.CreamText,
                    maxLines = 1
                )
                Text(
                    text = hud.townLevelText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TownColors.GoldText,
                    maxLines = 1
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        TopIconButton(
            symbol = if (hud.soundOn) "♪" else "✕",
            contentDesc = stringResource(R.string.cd_sound),
            tag = "sound_button",
            onClick = onToggleSound
        )
        TopIconButton(
            symbol = "?",
            contentDesc = stringResource(R.string.cd_help),
            tag = "help_button",
            onClick = onHelpClick
        )
    }
}

@Composable
private fun ResourcePill(
    label: String,
    value: String,
    bumpTick: Int,
    compact: Boolean,
    icon: @Composable () -> Unit
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bumpTick) {
        if (bumpTick > 0) {
            scale.snapTo(1.14f)
            scale.animateTo(1f, tween(300))
        }
    }
    Surface(
        modifier = Modifier.scale(scale.value),
        shape = RoundedCornerShape(8.dp),
        color = TownColors.WoodDeep,
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 4.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            icon()
            Column {
                if (!compact) {
                    Text(
                        text = label.uppercase(),
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = TownColors.GoldAccent
                    )
                }
                Text(
                    text = value,
                    fontSize = if (compact) 13.5.sp else 15.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TownColors.CreamText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun TopIconButton(
    symbol: String,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(8.dp),
        color = TownColors.WoodDeep,
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TownColors.GoldText
            )
        }
    }
}

@Composable
fun GoalCard(
    goal: GoalProgress,
    compactWidth: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(max = if (compactWidth) 200.dp else 252.dp),
        shape = RoundedCornerShape(10.dp),
        color = TownColors.WoodCard,
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.next_goal).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                color = TownColors.GoldAccent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = goal.text,
                fontSize = if (compactWidth) 12.5.sp else 13.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TownColors.CreamText
            )
            if (goal.rewardText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = goal.rewardText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TownColors.RewardGreen
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            val frac = (goal.current.toFloat() / goal.target.coerceAtLeast(1)).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x29FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(TownColors.GoalBarStart, TownColors.GoalBarEnd)
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun HintPill(hint: String, modifier: Modifier = Modifier) {
    if (hint.isBlank()) return
    Surface(
        modifier = modifier.widthIn(max = 420.dp),
        shape = RoundedCornerShape(999.dp),
        color = TownColors.WoodDeep,
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Text(
            text = hint,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = TownColors.GoldLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CameraControlStack(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CamBtn("+", stringResource(R.string.cd_zoom_in), "zoom_in", onZoomIn)
        CamBtn("−", stringResource(R.string.cd_zoom_out), "zoom_out", onZoomOut)
        CamBtn("⟲", stringResource(R.string.cd_rot_left), "rot_left", onRotateLeft)
        CamBtn("⟳", stringResource(R.string.cd_rot_right), "rot_right", onRotateRight)
        CamBtn("⌂", stringResource(R.string.cd_home), "home_button", onHome, fontSize = 15)
    }
}

@Composable
private fun CamBtn(
    symbol: String,
    desc: String,
    tag: String,
    onClick: () -> Unit,
    fontSize: Int = 19
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = desc },
        shape = RoundedCornerShape(9.dp),
        color = TownColors.WoodCard,
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TownColors.GoldText
            )
        }
    }
}

@Composable
fun MinimapCard(
    snapshot: MinimapSnapshot,
    compactWidth: Boolean,
    onJump: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val boxSize = if (compactWidth) 84.dp else 104.dp
    Surface(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = TownColors.MinimapGrass,
        border = BorderStroke(2.dp, TownColors.GoldBorder),
        shadowElevation = 6.dp
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width) * 2f - 1f
                        val nz = (offset.y / size.height) * 2f - 1f
                        onJump(nx, nz)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = (change.position.x / size.width) * 2f - 1f
                        val nz = (change.position.y / size.height) * 2f - 1f
                        onJump(nx, nz)
                    }
                }
        ) {
            val w = size.width
            val half = w * 0.5f
            val sc = half / (GameCatalog.WORLD_R + 8f)

            drawRect(TownColors.MinimapGrass)
            for (lk in GameCatalog.LAKES) {
                drawOval(
                    color = TownColors.MinimapLake,
                    topLeft = Offset(half + (lk.x - lk.rx) * sc, half + (lk.z - lk.rz) * sc),
                    size = Size(lk.rx * 2f * sc, lk.rz * 2f * sc)
                )
            }
            for (nd in snapshot.nodes) {
                val px = half + nd.x * sc
                val py = half + nd.z * sc
                val sz = 2.4.dp.toPx()
                drawRect(Color(nd.colorArgb), Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz))
            }
            for (bd in snapshot.buildings) {
                val px = half + bd.x * sc
                val py = half + bd.z * sc
                val sz = (bd.sizeDp * 0.6f).dp.toPx()
                drawRect(Color(bd.colorArgb), Offset(px - sz * 0.5f, py - sz * 0.5f), Size(sz, sz))
            }
            for ((vx, vz) in snapshot.villagers) {
                drawCircle(Color.White, 1.5.dp.toPx(), Offset(half + vx * sc, half + vz * sc))
            }
            val vw = snapshot.camDist * 1.15f * sc
            val vh = vw * 0.72f
            drawRect(
                color = Color(0xF2FFE27A),
                topLeft = Offset(half + snapshot.camTargetX * sc - vw * 0.5f, half + snapshot.camTargetZ * sc - vh * 0.5f),
                size = Size(vw, vh),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectionPanel(
    sel: SelectionPanelUi,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!sel.visible) return
    Surface(
        modifier = modifier.widthIn(max = 560.dp),
        shape = RoundedCornerShape(11.dp),
        color = Color(0xE0201409),
        border = BorderStroke(1.dp, TownColors.GoldBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = sel.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TownColors.CreamText
                )
                Text(
                    text = sel.desc,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = TownColors.ParchmentBody,
                    modifier = Modifier.weight(1f)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sel.actions.forEach { act ->
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .alpha(if (act.enabled) 1f else 0.45f)
                            .clickable(enabled = act.enabled) { onAction(act.actionId) }
                            .testTag("sel_action_${act.actionId}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TownColors.GoldBorder),
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF7A5220), Color(0xFF5D3D15))
                                    )
                                )
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = act.label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TownColors.CreamButton
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacementBar(
    placeText: String,
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(max = 520.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xEB201409),
        border = BorderStroke(1.dp, TownColors.GoldBorderBright),
        shadowElevation = 8.dp
    ) {
        FlowRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = placeText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TownColors.GoldLight,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            Button(
                onClick = onConfirm,
                enabled = canConfirm,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TownColors.GreenConfirmTop,
                    disabledContainerColor = Color(0x663F7A2C),
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, TownColors.GoldBorderBright),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_build")
            ) {
                Text(stringResource(R.string.btn_build_here), fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, TownColors.GoldBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TownColors.GoldText),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_build")
            ) {
                Text(stringResource(R.string.btn_cancel), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BuildDrawer(
    visible: Boolean,
    cards: List<BuildCardUi>,
    compactWidth: Boolean,
    onCardClick: (BuildingType) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = TownColors.WoodPanelSolid,
            border = BorderStroke(1.dp, TownColors.GoldBorder),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = stringResource(R.string.build_label),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = TownColors.GoldAccent,
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (compactWidth) 4 else 6),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = if (compactWidth) 260.dp else 210.dp)
                ) {
                    items(cards, key = { it.def.type.id }) { card ->
                        val cant = card.lockedReason != null || !card.canAfford || card.popFull
                        val borderColor = if (card.isSelected) TownColors.GoldBorderBright else TownColors.GoldBorder
                        val bgBrush = if (card.isSelected) {
                            Brush.verticalGradient(listOf(TownColors.WoodCardSelectedTop, TownColors.WoodCardSelectedBottom))
                        } else {
                            Brush.verticalGradient(listOf(TownColors.WoodCardTop, TownColors.WoodCardBottom))
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .alpha(if (cant) 0.55f else 1f)
                                .clickable { onCardClick(card.def.type) }
                                .testTag("build_card_${card.def.type.id}"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (card.isSelected) 2.dp else 1.5.dp, borderColor),
                            color = Color.Transparent
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(bgBrush)
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                BuildingCardIcon(card.def.type, size = if (compactWidth) 23.dp else 27.dp)
                                Text(
                                    text = card.def.name,
                                    fontSize = 11.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TownColors.CreamButton,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = card.costText,
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cant) TownColors.CostAlert else TownColors.GoldWarm,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Text(
                                    text = card.subText,
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    color = TownColors.ParchmentMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TechTreeDrawer(
    visible: Boolean,
    cards: List<TechCardUi>,
    researchBusy: Boolean,
    compactWidth: Boolean,
    onStartResearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            shape = RoundedCornerShape(14.dp),
            color = TownColors.TechPanelBg,
            border = BorderStroke(1.dp, TownColors.TechBorder),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.tech_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TownColors.TechTitle
                )
                Text(
                    text = stringResource(R.string.tech_sub),
                    fontSize = 12.5.sp,
                    color = TownColors.TechSub,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )
                val tierNames = listOf("TIER I", "TIER II", "TIER III")
                if (compactWidth) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (tier in 1..3) {
                            TechTierColumn(
                                tierTitle = tierNames[tier - 1],
                                cards = cards.filter { it.def.tier == tier },
                                researchBusy = researchBusy,
                                onStartResearch = onStartResearch
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (tier in 1..3) {
                            Box(modifier = Modifier.weight(1f)) {
                                TechTierColumn(
                                    tierTitle = tierNames[tier - 1],
                                    cards = cards.filter { it.def.tier == tier },
                                    researchBusy = researchBusy,
                                    onStartResearch = onStartResearch
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TechTierColumn(
    tierTitle: String,
    cards: List<TechCardUi>,
    researchBusy: Boolean,
    onStartResearch: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = tierTitle,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = TownColors.TechTierLabel
        )
        cards.forEach { card ->
            val borderColor = when {
                card.done -> TownColors.GoalBarStart
                card.active -> TownColors.TechProgEnd
                else -> Color(0x59B9D7FF)
            }
            val bgColor = if (card.done) TownColors.TechCardDoneBg else TownColors.TechCardBg
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (!card.done && !card.active && !card.unlocked) 0.55f else 1f),
                shape = RoundedCornerShape(11.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = card.def.name,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TownColors.CreamButton
                    )
                    Text(
                        text = card.def.desc,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TownColors.TechBody,
                        modifier = Modifier.padding(top = 3.dp, bottom = 6.dp)
                    )
                    if (!card.done && card.reqText.isNotEmpty()) {
                        Text(
                            text = card.reqText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TownColors.GoldWarm,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    when {
                        card.done -> {
                            Text(
                                text = "✓ Researched",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TownColors.RewardGreen
                            )
                        }
                        card.active -> {
                            Text(
                                text = "Researching… ${card.remainingSec}s",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TownColors.RewardGreen
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x29FFFFFF))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(card.progress)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(TownColors.TechProgStart, TownColors.TechProgEnd)
                                            )
                                        )
                                )
                            }
                        }
                        else -> {
                            val enabled = card.unlocked && !researchBusy && card.canAfford
                            Button(
                                onClick = { onStartResearch(card.def.id) },
                                enabled = enabled,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TownColors.TechBtnTop,
                                    disabledContainerColor = Color(0x5535608F),
                                    contentColor = Color.White,
                                    disabledContentColor = Color(0x88FFFFFF)
                                ),
                                border = BorderStroke(1.dp, TownColors.TechBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("tech_btn_${card.def.id}")
                            ) {
                                Text(
                                    text = "Research · ${card.def.cost.text()} · ${card.def.time.toInt()}s",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomActionRow(
    buildOpen: Boolean,
    techOpen: Boolean,
    researchBusy: Boolean,
    onToggleBuild: () -> Unit,
    onToggleResearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "researchDot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    Row(
        modifier = modifier.widthIn(max = 430.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleBuild)
                .testTag("build_toggle"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, TownColors.GoldBorderBright),
            shadowElevation = 8.dp,
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            if (buildOpen) listOf(Color(0xFF5D3D15), Color(0xFF45300F))
                            else listOf(TownColors.WoodButtonTop, TownColors.WoodButtonBottom)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BuildHammerIcon(24.dp)
                Text(
                    text = if (buildOpen) stringResource(R.string.btn_close) else stringResource(R.string.btn_build),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TownColors.CreamButton
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleResearch)
                .testTag("research_toggle"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, TownColors.TechBorder),
            shadowElevation = 8.dp,
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            if (techOpen) listOf(TownColors.TechToggleBottom, TownColors.TechToggleActiveBottom)
                            else listOf(TownColors.TechToggleTop, TownColors.TechToggleBottom)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResearchFlaskIcon(24.dp)
                Text(
                    text = if (techOpen) stringResource(R.string.btn_close) else stringResource(R.string.btn_research),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFEEF6FF)
                )
                if (researchBusy) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(Color(0xFFFFD94D))
                            .border(1.dp, Color(0x88FFFFFF), CircleShape)
                    )
                }
            }
        }
    }
}
