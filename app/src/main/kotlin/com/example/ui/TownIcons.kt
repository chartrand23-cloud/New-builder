package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.BuildingType

@Composable
fun WoodIcon(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        drawRoundRect(Color(0xFFA9743C), Offset(2f * s, 13f * s), Size(15f * s, 6f * s), CornerRadius(3f * s))
        drawCircle(Color(0xFFE0B878), 3.4f * s, Offset(18f * s, 16f * s))
        drawCircle(Color(0xFFB98A4E), 1.7f * s, Offset(18f * s, 16f * s))
        drawRoundRect(Color(0xFF8A5A2E), Offset(5f * s, 6f * s), Size(13f * s, 6f * s), CornerRadius(3f * s))
        drawCircle(Color(0xFFE0B878), 3f * s, Offset(19f * s, 9f * s))
    }
}

@Composable
fun StoneIcon(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        val base = Path().apply {
            moveTo(4f * s, 18f * s); lineTo(7f * s, 8f * s); lineTo(14f * s, 5f * s)
            lineTo(20f * s, 10f * s); lineTo(19f * s, 18f * s); close()
        }
        drawPath(base, Color(0xFF9AA3AB))
        val shade = Path().apply {
            moveTo(7f * s, 8f * s); lineTo(12f * s, 12f * s); lineTo(19f * s, 18f * s); lineTo(4f * s, 18f * s); close()
        }
        drawPath(shade, Color(0xFF7C868F))
        val hi = Path().apply {
            moveTo(14f * s, 5f * s); lineTo(12f * s, 12f * s); lineTo(20f * s, 10f * s); close()
        }
        drawPath(hi, Color(0xFFB6BFC7))
    }
}

@Composable
fun FoodIcon(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        drawLine(Color(0xFFD9A83C), Offset(12f * s, 21f * s), Offset(12f * s, 9f * s), strokeWidth = 2f * s)
        val wheat = Path().apply {
            moveTo(12f * s, 9f * s); cubicTo(8f * s, 9f * s, 6f * s, 6f * s, 6f * s, 3f * s)
            cubicTo(9f * s, 3f * s, 12f * s, 5f * s, 12f * s, 9f * s)
            moveTo(12f * s, 9f * s); cubicTo(16f * s, 9f * s, 18f * s, 6f * s, 18f * s, 3f * s)
            cubicTo(15f * s, 3f * s, 12f * s, 5f * s, 12f * s, 9f * s)
            moveTo(12f * s, 14f * s); cubicTo(8f * s, 14f * s, 6f * s, 11f * s, 6f * s, 8f * s)
            cubicTo(9f * s, 8f * s, 12f * s, 10f * s, 12f * s, 14f * s)
            moveTo(12f * s, 14f * s); cubicTo(16f * s, 14f * s, 18f * s, 11f * s, 18f * s, 8f * s)
            cubicTo(15f * s, 8f * s, 12f * s, 10f * s, 12f * s, 14f * s)
        }
        drawPath(wheat, Color(0xFFEEC25A))
    }
}

@Composable
fun PeopleIcon(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        drawCircle(Color(0xFFF2C894), 3.4f * s, Offset(9f * s, 8f * s))
        val p1 = Path().apply {
            moveTo(3f * s, 20f * s); cubicTo(3f * s, 15f * s, 6f * s, 13f * s, 9f * s, 13f * s)
            cubicTo(12f * s, 13f * s, 15f * s, 15f * s, 15f * s, 20f * s); close()
        }
        drawPath(p1, Color(0xFF4A7FB5))
        drawCircle(Color(0xFFE8B07E), 2.8f * s, Offset(17f * s, 9f * s))
        val p2 = Path().apply {
            moveTo(14f * s, 20f * s); cubicTo(14f * s, 16f * s, 16f * s, 14.5f * s, 18f * s, 14.5f * s)
            cubicTo(20f * s, 14.5f * s, 21.5f * s, 16f * s, 21.5f * s, 20f * s); close()
        }
        drawPath(p2, Color(0xFFB5563C))
    }
}

@Composable
fun BuildHammerIcon(size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        drawLine(Color(0xFFA9743C), Offset(7f * s, 9f * s), Offset(16f * s, 20f * s), strokeWidth = 3.2f * s, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(10f * s, 3f * s); lineTo(16f * s, 5f * s); lineTo(14f * s, 9f * s)
            lineTo(6f * s, 10f * s); lineTo(5f * s, 7f * s); close()
        }
        drawPath(head, Color(0xFFC7CED4))
    }
}

@Composable
fun ResearchFlaskIcon(size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        val glass = Path().apply {
            moveTo(10f * s, 3f * s); lineTo(14f * s, 3f * s); lineTo(14f * s, 5f * s)
            lineTo(12.8f * s, 5f * s); lineTo(12.8f * s, 9.2f * s); lineTo(17.4f * s, 17.5f * s)
            cubicTo(18.2f * s, 19f * s, 17.2f * s, 21f * s, 15.4f * s, 21f * s)
            lineTo(8.6f * s, 21f * s)
            cubicTo(6.8f * s, 21f * s, 5.8f * s, 19f * s, 6.6f * s, 17.5f * s)
            lineTo(11.2f * s, 9.2f * s); lineTo(11.2f * s, 5f * s); lineTo(10f * s, 5f * s); close()
        }
        drawPath(glass, Color(0xFFBFE6FF))
        val liq = Path().apply {
            moveTo(8.8f * s, 15f * s); lineTo(15.2f * s, 15f * s); lineTo(16.6f * s, 17.6f * s)
            cubicTo(17f * s, 18.4f * s, 16.5f * s, 19.5f * s, 15.5f * s, 19.5f * s)
            lineTo(8.5f * s, 19.5f * s)
            cubicTo(7.5f * s, 19.5f * s, 7f * s, 18.4f * s, 7.4f * s, 17.6f * s); close()
        }
        drawPath(liq, Color(0xFF7FC24F))
        drawCircle(Color(0xFFEAFFEA), 0.9f * s, Offset(11f * s, 17.6f * s))
        drawCircle(Color(0xFFEAFFEA), 0.7f * s, Offset(13.6f * s, 18.6f * s))
    }
}

@Composable
fun BuildingCardIcon(type: BuildingType, size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.width / 24f
        when (type) {
            BuildingType.VILLAGER -> {
                drawCircle(Color(0xFFF2C894), 3.6f * s, Offset(12f * s, 7f * s))
                val body = Path().apply {
                    moveTo(5f * s, 21f * s); cubicTo(5f * s, 15.5f * s, 8.5f * s, 13.5f * s, 12f * s, 13.5f * s)
                    cubicTo(15.5f * s, 13.5f * s, 19f * s, 15.5f * s, 19f * s, 21f * s); close()
                }
                drawPath(body, Color(0xFF4A7FB5))
                val hat = Path().apply {
                    moveTo(6.5f * s, 6.5f * s); lineTo(17.5f * s, 6.5f * s); lineTo(15.5f * s, 3f * s); lineTo(8.5f * s, 3f * s); close()
                }
                drawPath(hat, Color(0xFFE6BC4E))
            }
            BuildingType.HOUSE -> {
                drawRect(Color(0xFFF3E3C2), Offset(5f * s, 11f * s), Size(14f * s, 9f * s))
                val roof = Path().apply {
                    moveTo(2f * s, 11f * s); lineTo(12f * s, 2.5f * s); lineTo(22f * s, 11f * s); close()
                }
                drawPath(roof, Color(0xFFA8442F))
                drawRect(Color(0xFF5D3D1E), Offset(10f * s, 14f * s), Size(4f * s, 6f * s))
            }
            BuildingType.ROW_HOUSES -> {
                drawRect(Color(0xFFF3E3C2), Offset(2f * s, 10f * s), Size(6f * s, 9f * s))
                drawRect(Color(0xFFE8D3AC), Offset(9f * s, 9f * s), Size(6f * s, 10f * s))
                drawRect(Color(0xFFF3E3C2), Offset(16f * s, 10f * s), Size(6f * s, 9f * s))
                val r1 = Path().apply { moveTo(1f * s, 10f * s); lineTo(5f * s, 5.5f * s); lineTo(9f * s, 10f * s); close() }
                val r2 = Path().apply { moveTo(8f * s, 9f * s); lineTo(12f * s, 4f * s); lineTo(16f * s, 9f * s); close() }
                val r3 = Path().apply { moveTo(15f * s, 10f * s); lineTo(19f * s, 5.5f * s); lineTo(23f * s, 10f * s); close() }
                drawPath(r1, Color(0xFFA8442F)); drawPath(r2, Color(0xFFA8442F)); drawPath(r3, Color(0xFFA8442F))
                drawRect(Color(0xFF5D3D1E), Offset(4f * s, 14f * s), Size(2f * s, 5f * s))
                drawRect(Color(0xFF5D3D1E), Offset(11f * s, 13.5f * s), Size(2f * s, 5.5f * s))
                drawRect(Color(0xFF5D3D1E), Offset(18f * s, 14f * s), Size(2f * s, 5f * s))
            }
            BuildingType.STONE_HOUSE -> {
                drawRect(Color(0xFFA8A29A), Offset(5.5f * s, 10f * s), Size(13f * s, 11f * s))
                val roof = Path().apply {
                    moveTo(2.5f * s, 10.5f * s); lineTo(12f * s, 2.5f * s); lineTo(21.5f * s, 10.5f * s); close()
                }
                drawPath(roof, Color(0xFF3F6391))
                drawRect(Color(0xFF5D3D1E), Offset(10.2f * s, 15f * s), Size(3.6f * s, 6f * s))
                drawRect(Color(0xFFFFD977), Offset(7f * s, 11.5f * s), Size(2.6f * s, 2.6f * s))
                drawRect(Color(0xFFFFD977), Offset(14.4f * s, 11.5f * s), Size(2.6f * s, 2.6f * s))
            }
            BuildingType.BAKERY -> {
                val loaf = Path().apply {
                    moveTo(3f * s, 20f * s)
                    cubicTo(3f * s, 13f * s, 7f * s, 9f * s, 12f * s, 9f * s)
                    cubicTo(17f * s, 9f * s, 21f * s, 13f * s, 21f * s, 20f * s); close()
                }
                drawPath(loaf, Color(0xFFD99A4E))
                drawLine(Color(0xFFA86A2A), Offset(7.5f * s, 13f * s), Offset(9.5f * s, 15.5f * s), strokeWidth = 1.8f * s)
                drawLine(Color(0xFFA86A2A), Offset(11f * s, 12f * s), Offset(13f * s, 14.5f * s), strokeWidth = 1.8f * s)
                drawLine(Color(0xFFA86A2A), Offset(14.5f * s, 13f * s), Offset(16.5f * s, 15.5f * s), strokeWidth = 1.8f * s)
                drawLine(Color(0xFF8A5A2E), Offset(4f * s, 20.5f * s), Offset(20f * s, 20.5f * s), strokeWidth = 2.2f * s)
            }
            BuildingType.FARM -> {
                drawLine(Color(0xFFD9A83C), Offset(12f * s, 21f * s), Offset(12f * s, 9f * s), strokeWidth = 2f * s)
                drawCircle(Color(0xFFEEC25A), 3f * s, Offset(9f * s, 7f * s))
                drawCircle(Color(0xFFEEC25A), 3f * s, Offset(15f * s, 7f * s))
                drawCircle(Color(0xFFEEC25A), 3f * s, Offset(9f * s, 12f * s))
                drawCircle(Color(0xFFEEC25A), 3f * s, Offset(15f * s, 12f * s))
                drawLine(Color(0xFF7A5A34), Offset(3f * s, 21f * s), Offset(21f * s, 21f * s), strokeWidth = 2.4f * s)
            }
            BuildingType.LUMBER -> {
                drawCircle(Color(0xFFC7CED4), 6.5f * s, Offset(12f * s, 11f * s))
                drawCircle(Color(0xFF6E767E), 2f * s, Offset(12f * s, 11f * s))
                drawRoundRect(Color(0xFFA9743C), Offset(4f * s, 18.5f * s), Size(16f * s, 2.8f * s), CornerRadius(1.4f * s))
            }
            BuildingType.QUARRY -> {
                drawLine(Color(0xFF4F3418), Offset(4f * s, 20f * s), Offset(15f * s, 9f * s), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFF8A5A2E), Offset(4f * s, 20f * s), Offset(15f * s, 9f * s), strokeWidth = 2.2f * s)
                val head = Path().apply {
                    moveTo(9f * s, 4f * s); cubicTo(14f * s, 3f * s, 19f * s, 5f * s, 21f * s, 9f * s)
                    cubicTo(17f * s, 8f * s, 13f * s, 8f * s, 10f * s, 10f * s); close()
                }
                drawPath(head, Color(0xFF9AA3AB))
                val rock = Path().apply {
                    moveTo(3f * s, 21f * s); lineTo(6f * s, 15f * s); lineTo(10f * s, 17f * s); lineTo(9f * s, 21f * s); close()
                }
                drawPath(rock, Color(0xFF7C868F))
            }
            BuildingType.WORKSHOP -> {
                drawCircle(Color(0xFFB08A3C), 7f * s, Offset(12f * s, 12f * s), style = Stroke(width = 4f * s))
                drawCircle(Color(0xFF5D3D15), 3.4f * s, Offset(12f * s, 12f * s))
            }
            BuildingType.WINDMILL -> {
                val tower = Path().apply {
                    moveTo(9f * s, 22f * s); lineTo(10.5f * s, 10f * s); lineTo(13.5f * s, 10f * s); lineTo(15f * s, 22f * s); close()
                }
                drawPath(tower, Color(0xFFF3E3C2))
                drawLine(Color(0xFF6E4A26), Offset(12f * s, 2f * s), Offset(12f * s, 15f * s), strokeWidth = 1.6f * s)
                drawLine(Color(0xFF6E4A26), Offset(5f * s, 9f * s), Offset(19f * s, 9f * s), strokeWidth = 1.6f * s)
                val sail1 = Path().apply { moveTo(12f * s, 2f * s); lineTo(15f * s, 2f * s); lineTo(12f * s, 8f * s); close() }
                val sail2 = Path().apply { moveTo(19f * s, 9f * s); lineTo(19f * s, 12f * s); lineTo(13f * s, 9f * s); close() }
                val sail3 = Path().apply { moveTo(5f * s, 9f * s); lineTo(5f * s, 6f * s); lineTo(11f * s, 9f * s); close() }
                drawPath(sail1, Color.White); drawPath(sail2, Color.White); drawPath(sail3, Color.White)
            }
            BuildingType.PARK -> {
                drawLine(Color(0xFF7FC4EA), Offset(12f * s, 3f * s), Offset(12f * s, 12f * s), strokeWidth = 2f * s)
                drawLine(Color(0xFF7FC4EA), Offset(12f * s, 5f * s), Offset(7f * s, 9f * s), strokeWidth = 1.8f * s)
                drawLine(Color(0xFF7FC4EA), Offset(12f * s, 5f * s), Offset(17f * s, 9f * s), strokeWidth = 1.8f * s)
                val basin = Path().apply {
                    moveTo(4f * s, 14f * s); lineTo(20f * s, 14f * s); lineTo(18f * s, 19f * s); lineTo(6f * s, 19f * s); close()
                }
                drawPath(basin, Color(0xFFA8A29A))
                drawOval(Color(0xFF3D8FC4), Offset(4f * s, 12.5f * s), Size(16f * s, 3.2f * s))
                drawLine(Color(0xFF5DA24A), Offset(3f * s, 21.5f * s), Offset(21f * s, 21.5f * s), strokeWidth = 2.4f * s)
            }
            BuildingType.TOWN_HALL -> Unit
        }
    }
}
