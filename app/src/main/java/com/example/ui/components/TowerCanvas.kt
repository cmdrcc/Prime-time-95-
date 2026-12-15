package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.assets.AssetManifest
import com.example.sim.engine.TowerNavigationEngine
import com.example.sim.model.CharacterRole
import com.example.sim.model.GameState
import com.example.sim.model.RoomId
import com.example.sim.model.TowerCharacter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun TowerSectionView(
  gameState: GameState,
  reducedMotion: Boolean,
  highContrast: Boolean,
  onRoomTapped: (RoomId) -> Unit,
  modifier: Modifier = Modifier,
) {
  var pulsePhase by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(reducedMotion) {
    if (!reducedMotion) {
      while (true) {
        delay(60L)
        pulsePhase = (pulsePhase + 0.14f) % 6.283f
      }
    }
  }

  val textMeasurer = rememberTextMeasurer()

  // Load 16-bit SVGA building component bitmaps (imageResource caches via remember internally)
  val wallBmp = ImageBitmap.imageResource(R.drawable.bldg_exterior_wall)
  val corridorBmp = ImageBitmap.imageResource(R.drawable.bldg_corridor_tile)
  val shaftBmp = ImageBitmap.imageResource(R.drawable.bldg_elevator_shaft)
  val elevDoorsBmp = ImageBitmap.imageResource(R.drawable.bldg_elevator_doors)
  val officeDoorBmp = ImageBitmap.imageResource(R.drawable.bldg_office_door)
  val receptionDeskBmp = ImageBitmap.imageResource(R.drawable.bldg_reception_desk)
  val windowBmp = ImageBitmap.imageResource(R.drawable.bldg_window)
  val staircaseBmp = ImageBitmap.imageResource(R.drawable.bldg_staircase)
  val plantBmp = ImageBitmap.imageResource(R.drawable.bldg_plant)
  val signageBmp = ImageBitmap.imageResource(R.drawable.bldg_signage)

  // Load 16-bit SVGA animated character sprite sheets (5 frames: Idle + Walk 1..4)
  val playerSheet = ImageBitmap.imageResource(R.drawable.char_director_sheet)
  val rival1Sheet = ImageBitmap.imageResource(R.drawable.char_rival_maxxtv_sheet)
  val rival2Sheet = ImageBitmap.imageResource(R.drawable.char_rival_crown_sheet)
  val engineerSheet = ImageBitmap.imageResource(R.drawable.char_engineer_sheet)
  val newsEditorSheet = ImageBitmap.imageResource(R.drawable.char_news_editor_sheet)
  val charSheets = remember(playerSheet, rival1Sheet, rival2Sheet, engineerSheet, newsEditorSheet) {
    mapOf(
      CharacterRole.PLAYER to playerSheet,
      CharacterRole.RIVAL_1_MANAGER to rival1Sheet,
      CharacterRole.RIVAL_2_MANAGER to rival2Sheet,
      CharacterRole.ENGINEER to engineerSheet,
      CharacterRole.NEWS_RUNNER to newsEditorSheet,
    )
  }

  Column(modifier = modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .background(Color(0xFF0B1120))
    ) {
      if (!highContrast) {
        Image(
          painter = painterResource(id = AssetManifest.stationSkyline.drawableRes),
          contentDescription = "1995 city skyline behind television tower",
          contentScale = ContentScale.Crop,
          alpha = 0.45f,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .testTag("tower_canvas")
          .pointerInput(Unit) {
            detectTapGestures { offset ->
              val w = size.width.toFloat()
              val h = size.height.toFloat()
              val antennaHeight = h * 0.13f
              val towerTop = antennaHeight
              val towerBottom = h * 0.97f
              val floorHeight = (towerBottom - towerTop) / 8f
              val towerLeft = w * 0.05f
              val towerRight = w * 0.95f

              if (offset.x in towerLeft..towerRight && offset.y in towerTop..towerBottom) {
                val floorFromTop = ((offset.y - towerTop) / floorHeight).toInt().coerceIn(0, 7)
                val tappedFloor = 8 - floorFromTop
                val relX = ((offset.x - towerLeft) / (towerRight - towerLeft)).coerceIn(0f, 1f)
                val roomsOnFloor = RoomId.entries.filter { it.floor == tappedFloor }
                val nearest = roomsOnFloor.minByOrNull { abs(it.xFraction - relX) }
                if (nearest != null) {
                  onRoomTapped(nearest)
                }
              }
            }
          }
      ) {
        val w = size.width
        val h = size.height
        val antennaHeight = h * 0.13f
        val towerTop = antennaHeight
        val towerBottom = h * 0.97f
        val towerLeft = w * 0.05f
        val towerRight = w * 0.95f
        val towerWidth = towerRight - towerLeft
        val floorHeight = (towerBottom - towerTop) / 8f

        // 1. Rooftop Broadcast Antenna & Animated Signal Waves
        drawBroadcastAntenna(
          centerX = w * 0.50f,
          baseY = towerTop,
          height = antennaHeight * 0.90f,
          pulsePhase = pulsePhase,
          reducedMotion = reducedMotion,
          coveragePercent = gameState.infrastructure.coveragePercent,
        )

        // 2. Building Frame & Exterior Brick Edges
        drawRoundRect(
          color = if (highContrast) Color.Black else Color(0xFF182235),
          topLeft = Offset(towerLeft, towerTop),
          size = Size(towerWidth, towerBottom - towerTop),
          cornerRadius = CornerRadius(8f, 8f),
        )

        // 3. Draw 8 Floors with SVGA Corridor Tiles, Doors, Windows, Plants & Props
        for (floor in 1..8) {
          val indexFromTop = 8 - floor
          val yTop = towerTop + indexFromTop * floorHeight
          val roomsOnFloor = RoomId.entries.filter { it.floor == floor }

          if (!highContrast) {
            // Tiled SVGA office corridor backdrop across floor
            val tileSize = floorHeight.roundToInt().coerceAtLeast(16)
            var tx = towerLeft.roundToInt()
            val endX = towerRight.roundToInt()
            while (tx < endX) {
              val drawW = (endX - tx).coerceAtMost(tileSize)
              drawImage(
                image = corridorBmp,
                dstOffset = IntOffset(tx, yTop.roundToInt()),
                dstSize = IntSize(drawW, tileSize),
                alpha = 0.72f,
                filterQuality = FilterQuality.None,
              )
              tx += tileSize
            }
            // Exterior brick edge strips on left & right tower walls
            val wallStrip = (towerWidth * 0.025f).roundToInt().coerceAtLeast(8)
            drawImage(
              image = wallBmp,
              dstOffset = IntOffset(towerLeft.roundToInt(), yTop.roundToInt()),
              dstSize = IntSize(wallStrip, tileSize),
              filterQuality = FilterQuality.None,
            )
            drawImage(
              image = wallBmp,
              dstOffset = IntOffset((towerRight - wallStrip).roundToInt(), yTop.roundToInt()),
              dstSize = IntSize(wallStrip, tileSize),
              filterQuality = FilterQuality.None,
            )
          } else {
            drawRect(
              color = Color(0xFF111111),
              topLeft = Offset(towerLeft + 2f, yTop + 2f),
              size = Size(towerWidth - 4f, floorHeight - 4f),
            )
          }

          // Floor slab divider
          drawLine(
            color = if (highContrast) Color.White else Color(0xFF14121D),
            start = Offset(towerLeft, yTop + floorHeight),
            end = Offset(towerRight, yTop + floorHeight),
            strokeWidth = 3f,
          )

          // Floor number badge
          drawText(
            textMeasurer = textMeasurer,
            text = "${floor}F",
            topLeft = Offset(towerLeft + 10f, yTop + 5f),
            style = TextStyle(
              color = if (highContrast) Color.Yellow else Color(0xFFFFB000),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            ),
          )

          // Stairwell sprite on far-right corridor edge
          if (!highContrast) {
            val stairSize = (floorHeight * 0.72f).roundToInt().coerceAtLeast(16)
            drawImage(
              image = staircaseBmp,
              dstOffset = IntOffset((towerRight - stairSize - 10).roundToInt(), (yTop + floorHeight - stairSize - 2).roundToInt()),
              dstSize = IntSize(stairSize, stairSize),
              alpha = 0.85f,
              filterQuality = FilterQuality.None,
            )
          }

          // Draw Room Doors, Windows, Plants, Reception Desk & Plaques
          for (room in roomsOnFloor) {
            val isOpen = room.isOpenAt(gameState.time.hour)
            val centerX = towerLeft + towerWidth * room.xFraction
            val boxW = if (roomsOnFloor.size == 1) towerWidth * 0.38f else towerWidth * 0.34f
            val leftX = (centerX - boxW / 2f).coerceIn(towerLeft + 12f, towerRight - boxW - 18f)

            if (!highContrast) {
              val doorH = (floorHeight * 0.64f).roundToInt().coerceAtLeast(18)
              val doorW = (doorH * 0.75f).roundToInt().coerceAtLeast(14)
              drawImage(
                image = officeDoorBmp,
                dstOffset = IntOffset((centerX - doorW / 2f).roundToInt(), (yTop + floorHeight - doorH - 2).roundToInt()),
                dstSize = IntSize(doorW, doorH),
                alpha = if (isOpen) 1f else 0.48f,
                filterQuality = FilterQuality.None,
              )

              val winSize = (floorHeight * 0.42f).roundToInt().coerceAtLeast(12)
              drawImage(
                image = windowBmp,
                dstOffset = IntOffset((leftX + 4f).roundToInt(), (yTop + floorHeight * 0.34f).roundToInt()),
                dstSize = IntSize(winSize, winSize),
                filterQuality = FilterQuality.None,
              )

              val plantH = (floorHeight * 0.44f).roundToInt().coerceAtLeast(12)
              val plantW = (plantH * 0.66f).roundToInt().coerceAtLeast(8)
              drawImage(
                image = plantBmp,
                dstOffset = IntOffset((centerX + doorW * 0.55f).roundToInt(), (yTop + floorHeight - plantH - 2).roundToInt()),
                dstSize = IntSize(plantW, plantH),
                filterQuality = FilterQuality.None,
              )

              if (room == RoomId.RECEPTION) {
                val deskW = (floorHeight * 1.15f).roundToInt().coerceAtLeast(24)
                val deskH = (deskW * 0.5f).roundToInt().coerceAtLeast(12)
                drawImage(
                  image = receptionDeskBmp,
                  dstOffset = IntOffset((centerX - deskW * 0.8f).roundToInt(), (yTop + floorHeight - deskH - 2).roundToInt()),
                  dstSize = IntSize(deskW, deskH),
                  filterQuality = FilterQuality.None,
                )
              }

              if (floor % 2 == 0) {
                val signW = (floorHeight * 0.55f).roundToInt().coerceAtLeast(16)
                val signH = (signW * 0.5f).roundToInt().coerceAtLeast(8)
                drawImage(
                  image = signageBmp,
                  dstOffset = IntOffset((leftX + boxW - signW - 4f).roundToInt(), (yTop + floorHeight * 0.38f).roundToInt()),
                  dstSize = IntSize(signW, signH),
                  filterQuality = FilterQuality.None,
                )
              }
            }

            // Room Name Plaque
            val labelText = if (isOpen) room.shortName else "${room.shortName} (Closed)"
            drawRoundRect(
              color = if (isOpen) Color(room.accentHex).copy(alpha = 0.92f) else Color(0xFF334155),
              topLeft = Offset(centerX - boxW * 0.44f, yTop + 4f),
              size = Size(boxW * 0.88f, (floorHeight * 0.27f).coerceIn(18f, 28f)),
              cornerRadius = CornerRadius(4f, 4f),
            )
            drawText(
              textMeasurer = textMeasurer,
              text = labelText,
              topLeft = Offset(centerX - boxW * 0.40f, yTop + 6f),
              style = TextStyle(
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
          }
        }

        // 4. Central Elevator Shaft & Animated Brass Cab
        val elevX = towerLeft + towerWidth * TowerNavigationEngine.ELEVATOR_X
        val shaftW = (towerWidth * 0.088f).coerceAtLeast(34f)
        for (floor in 1..8) {
          val indexFromTop = 8 - floor
          val yTop = towerTop + indexFromTop * floorHeight
          if (!highContrast) {
            drawImage(
              image = shaftBmp,
              dstOffset = IntOffset((elevX - shaftW / 2f).roundToInt(), yTop.roundToInt()),
              dstSize = IntSize(shaftW.roundToInt(), floorHeight.roundToInt()),
              filterQuality = FilterQuality.None,
            )
          } else {
            drawRect(Color(0xFF0F172A), Offset(elevX - shaftW / 2f, yTop), Size(shaftW, floorHeight))
          }
        }
        val cabFloorFromTop = 8f - gameState.elevatorFloor.coerceIn(1f, 8f)
        val cabY = towerTop + cabFloorFromTop * floorHeight + 2f
        val cabH = (floorHeight - 4f).roundToInt().coerceAtLeast(16)
        drawImage(
          image = elevDoorsBmp,
          dstOffset = IntOffset((elevX - shaftW * 0.44f).roundToInt(), cabY.roundToInt()),
          dstSize = IntSize((shaftW * 0.88f).roundToInt(), cabH),
          filterQuality = FilterQuality.None,
        )

        // 5. Animated SVGA Character Sprite Sheets (Idle + 4-Frame Walk Cycle)
        val sortedChars = gameState.characters.sortedBy { if (it.role == CharacterRole.PLAYER) 1 else 0 }
        for (ch in sortedChars) {
          val charFloor = if (ch.inElevator) ch.elevatorYFloor else ch.currentFloor.toFloat()
          val yFloorTop = towerTop + (8f - charFloor) * floorHeight
          val charX = towerLeft + towerWidth * ch.xFraction
          val footY = yFloorTop + floorHeight - 3f
          val sheet = charSheets[ch.role] ?: charSheets.getValue(CharacterRole.PLAYER)
          drawSpriteCharacter(ch, sheet, charX, footY, floorHeight, textMeasurer)
        }

        // Outer building frame stroke
        drawRoundRect(
          color = if (highContrast) Color.White else Color(0xFF94A3B8),
          topLeft = Offset(towerLeft, towerTop),
          size = Size(towerWidth, towerBottom - towerTop),
          cornerRadius = CornerRadius(8f, 8f),
          style = Stroke(width = 3f),
        )
      }
    }

    // Accessible Quick Room Strip (48dp+ touch targets)
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RoomId.entries.sortedBy { it.floor }.forEach { room ->
          val open = room.isOpenAt(gameState.time.hour)
          Surface(
            color = if (open) Color(room.accentHex).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(
              1.dp,
              if (open) Color(room.accentHex) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            ),
            modifier = Modifier
              .height(48.dp)
              .testTag("quick_room_${room.name.lowercase()}")
              .clickable { onRoomTapped(room) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (!open) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = "Closed",
                  modifier = Modifier.size(14.dp),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
              }
              Column {
                Text(
                  text = "${room.floor}F · ${room.shortName}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = room.hoursText(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun DrawScope.drawBroadcastAntenna(
  centerX: Float,
  baseY: Float,
  height: Float,
  pulsePhase: Float,
  reducedMotion: Boolean,
  coveragePercent: Int,
) {
  val topY = baseY - height
  val halfBase = height * 0.24f
  val latticePath = Path().apply {
    moveTo(centerX - halfBase, baseY)
    lineTo(centerX, topY)
    lineTo(centerX + halfBase, baseY)
    close()
  }
  drawPath(latticePath, color = Color(0xFFE03E3E), style = Stroke(width = 3f))
  drawLine(Color.White, Offset(centerX - halfBase * 0.6f, baseY - height * 0.35f), Offset(centerX + halfBase * 0.6f, baseY - height * 0.35f), 2f)
  drawLine(Color.White, Offset(centerX - halfBase * 0.3f, baseY - height * 0.70f), Offset(centerX + halfBase * 0.3f, baseY - height * 0.70f), 2f)

  val beaconAlpha = if (reducedMotion) 0.9f else (0.45f + 0.55f * ((sin(pulsePhase * 2f) + 1f) / 2f))
  drawCircle(
    color = Color(0xFFFF4D4D).copy(alpha = beaconAlpha),
    radius = 6f,
    center = Offset(centerX, topY),
  )

  val waveCount = (coveragePercent / 25).coerceIn(2, 4)
  for (i in 1..waveCount) {
    val offset = if (reducedMotion) 0f else ((pulsePhase / 6.283f) * 14f)
    val r = 10f + i * 14f + offset
    drawArc(
      color = Color(0xFF39FF88).copy(alpha = (0.55f - i * 0.1f).coerceAtLeast(0.15f)),
      startAngle = -55f,
      sweepAngle = 110f,
      useCenter = false,
      topLeft = Offset(centerX - r, topY - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = 2f),
    )
    drawArc(
      color = Color(0xFF39FF88).copy(alpha = (0.55f - i * 0.1f).coerceAtLeast(0.15f)),
      startAngle = 125f,
      sweepAngle = 110f,
      useCenter = false,
      topLeft = Offset(centerX - r, topY - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = 2f),
    )
  }
}

private fun DrawScope.drawSpriteCharacter(
  ch: TowerCharacter,
  sheet: ImageBitmap,
  centerX: Float,
  footY: Float,
  floorHeight: Float,
  textMeasurer: TextMeasurer,
) {
  val frameW = sheet.width / 5
  val frameH = sheet.height
  val isWalking = ch.walkPhase > 0f && !ch.inElevator
  val frameIndex = if (!isWalking) 0 else 1 + ((ch.walkPhase / 1.57f).toInt() % 4)

  val dstH = (floorHeight * 0.72f).roundToInt().coerceIn(24, 68)
  val dstW = (dstH * (frameW.toFloat() / frameH.toFloat())).roundToInt().coerceAtLeast(16)

  drawImage(
    image = sheet,
    srcOffset = IntOffset(frameIndex * frameW, 0),
    srcSize = IntSize(frameW, frameH),
    dstOffset = IntOffset((centerX - dstW / 2f).roundToInt(), (footY - dstH).roundToInt()),
    dstSize = IntSize(dstW, dstH),
    filterQuality = FilterQuality.None,
  )

  if (ch.role == CharacterRole.PLAYER) {
    drawText(
      textMeasurer = textMeasurer,
      text = "YOU",
      topLeft = Offset(centerX - 11f, footY - dstH - 13f),
      style = TextStyle(
        color = Color(0xFF39FF88),
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
      ),
    )
  }
}
