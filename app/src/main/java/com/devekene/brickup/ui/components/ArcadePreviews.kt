package com.devekene.brickup.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.BrickPaletteColors
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.PaddleThemeId
import com.devekene.brickup.ui.theme.CardStroke
import com.devekene.brickup.ui.theme.DeepSlate
import com.devekene.brickup.ui.theme.ObsidianVoid
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MiniLevelPreview(
  cells: List<BrickCell>,
  cols: Int,
  rows: Int,
  modifier: Modifier = Modifier,
) {
  Canvas(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(ObsidianVoid)
      .border(1.dp, CardStroke.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
  ) {
    val padX = size.width * 0.08f
    val padY = size.height * 0.12f
    val usableW = size.width - padX * 2f
    val usableH = size.height - padY * 2f
    val gap = 2f
    val brickW = ((usableW - gap * (cols - 1)) / cols.coerceAtLeast(1)).coerceAtLeast(2f)
    val brickH = ((usableH - gap * (rows - 1)) / rows.coerceAtLeast(1)).coerceAtLeast(2f)

    for (cell in cells) {
      if (cell.type == BrickType.EMPTY) continue
      val x = padX + cell.col * (brickW + gap)
      val y = padY + cell.row * (brickH + gap)
      val color = when (cell.type) {
        BrickType.EXPLOSIVE -> Color(0xFFFF5252)
        BrickType.BUMPER -> Color(0xFFFFB800)
        BrickType.ARMORED_2 -> Color(0xFF00E5FF)
        BrickType.ARMORED_3 -> Color(0xFF9D4EDD)
        else -> BrickPaletteColors[cell.colorIndex.mod(BrickPaletteColors.size)]
      }
      drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(brickW, brickH),
        cornerRadius = CornerRadius(2f, 2f),
      )
    }
  }
}

@Composable
fun AnimatedThemeShowcase(
  theme: PaddleThemeId,
  modifier: Modifier = Modifier,
) {
  var phase by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(theme) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nanos ->
        if (lastNanos != 0L) {
          val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
          phase += dt * 2.2f
        }
        lastNanos = nanos
      }
    }
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(DeepSlate)
      .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Subtle arcade grid
      val gridStep = 28.dp.toPx()
      var gx = 0f
      while (gx < w) {
        drawLine(CardStroke.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
        gx += gridStep
      }
      var gy = 0f
      while (gy < h) {
        drawLine(CardStroke.copy(alpha = 0.25f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        gy += gridStep
      }

      val paddleW = w * 0.36f
      val paddleH = 14.dp.toPx()
      val paddleCenterX = w * 0.5f + sin(phase * 0.9f) * (w * 0.22f)
      val paddleY = h * 0.74f

      // Ball bouncing arc above paddle
      val bounce = abs(sin(phase * 1.4f))
      val ballX = w * 0.5f + sin(phase * 0.9f) * (w * 0.25f)
      val ballY = paddleY - 14.dp.toPx() - bounce * (h * 0.42f)

      // Motion trail
      for (i in 4 downTo 1) {
        val pastPhase = phase - i * 0.09f
        val tbounce = abs(sin(pastPhase * 1.4f))
        val tx = w * 0.5f + sin(pastPhase * 0.9f) * (w * 0.25f)
        val ty = paddleY - 14.dp.toPx() - tbounce * (h * 0.42f)
        drawCircle(
          color = theme.ballTrailColor.copy(alpha = (5 - i) * 0.11f),
          radius = (11f - i * 1.4f).dp.toPx() * 0.6f,
          center = Offset(tx, ty),
        )
      }

      // Ball glow + core
      drawCircle(
        color = theme.ballTrailColor.copy(alpha = 0.28f),
        radius = 13.dp.toPx(),
        center = Offset(ballX, ballY),
      )
      drawCircle(
        color = theme.ballCoreColor,
        radius = 7.dp.toPx(),
        center = Offset(ballX, ballY),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = 2.6.dp.toPx(),
        center = Offset(ballX - 2.dp.toPx(), ballY - 2.dp.toPx()),
      )

      // Paddle outer glow
      drawRoundRect(
        color = theme.paddleStartColor.copy(alpha = 0.24f),
        topLeft = Offset(paddleCenterX - paddleW * 0.5f - 4f, paddleY - 4f),
        size = Size(paddleW + 8f, paddleH + 8f),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
      )

      // Paddle body
      drawRoundRect(
        brush = Brush.horizontalGradient(
          colors = listOf(theme.paddleStartColor, theme.paddleEndColor),
          startX = paddleCenterX - paddleW * 0.5f,
          endX = paddleCenterX + paddleW * 0.5f,
        ),
        topLeft = Offset(paddleCenterX - paddleW * 0.5f, paddleY),
        size = Size(paddleW, paddleH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
      )

      // Paddle core highlight strip
      drawRoundRect(
        color = theme.paddleCoreGlow.copy(alpha = 0.85f),
        topLeft = Offset(paddleCenterX - paddleW * 0.32f, paddleY + paddleH * 0.25f),
        size = Size(paddleW * 0.64f, paddleH * 0.28f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )

      drawRoundRect(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(paddleCenterX - paddleW * 0.5f, paddleY),
        size = Size(paddleW, paddleH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.5f),
      )
    }
  }
}
