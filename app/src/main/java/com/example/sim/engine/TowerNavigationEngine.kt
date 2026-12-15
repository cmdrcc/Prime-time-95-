package com.example.sim.engine

import com.example.sim.model.CharacterRole
import com.example.sim.model.GameState
import com.example.sim.model.RoomId
import com.example.sim.model.TowerCharacter
import kotlin.math.abs
import kotlin.math.sign

object TowerNavigationEngine {

  const val ELEVATOR_X = 0.50f

  fun initialCharacters(): List<TowerCharacter> {
    return listOf(
      TowerCharacter(
        id = "player",
        name = "Alex Vance (You)",
        role = CharacterRole.PLAYER,
        currentFloor = RoomId.EXECUTIVE_OFFICE.floor,
        xFraction = RoomId.EXECUTIVE_OFFICE.xFraction,
        elevatorYFloor = RoomId.EXECUTIVE_OFFICE.floor.toFloat(),
        statusText = "Ready",
      ),
      TowerCharacter(
        id = "npc_rival1",
        name = "Rex Sterling (Ch. 4)",
        role = CharacterRole.RIVAL_1_MANAGER,
        currentFloor = RoomId.COMPETITOR_OFFICES.floor,
        xFraction = 0.25f,
        targetFloor = RoomId.DISTRIBUTOR.floor,
        targetXFraction = RoomId.DISTRIBUTOR.xFraction,
        elevatorYFloor = 8f,
        statusText = "Scouting",
      ),
      TowerCharacter(
        id = "npc_rival2",
        name = "Eleanor Vance (Ch. 9)",
        role = CharacterRole.RIVAL_2_MANAGER,
        currentFloor = RoomId.ADVERTISING_AGENCY.floor,
        xFraction = 0.30f,
        targetFloor = RoomId.COMPETITOR_OFFICES.floor,
        targetXFraction = 0.34f,
        elevatorYFloor = 3f,
        statusText = "Pitching",
      ),
      TowerCharacter(
        id = "npc_eng",
        name = "Milo Spark (Chief Eng.)",
        role = CharacterRole.ENGINEER,
        currentFloor = RoomId.BROADCAST_ENGINEERING.floor,
        xFraction = 0.72f,
        targetFloor = RoomId.PRODUCTION_STUDIO.floor,
        targetXFraction = 0.65f,
        elevatorYFloor = 8f,
        statusText = "Signal Check",
      ),
      TowerCharacter(
        id = "npc_news",
        name = "Penny Scoop (Wire Desk)",
        role = CharacterRole.NEWS_RUNNER,
        currentFloor = RoomId.NEWSROOM.floor,
        xFraction = 0.35f,
        targetFloor = RoomId.RECEPTION.floor,
        targetXFraction = 0.36f,
        elevatorYFloor = 4f,
        statusText = "Teletype",
      ),
    )
  }

  fun sendPlayerToRoom(state: GameState, room: RoomId, instantTravel: Boolean): GameState {
    val updatedChars = state.characters.map { c ->
      if (c.role != CharacterRole.PLAYER) c
      else if (instantTravel) {
        c.copy(
          currentFloor = room.floor,
          xFraction = room.xFraction,
          targetFloor = null,
          targetXFraction = null,
          targetRoom = null,
          inElevator = false,
          elevatorYFloor = room.floor.toFloat(),
          statusText = room.shortName,
        )
      } else {
        c.copy(
          targetFloor = room.floor,
          targetXFraction = room.xFraction,
          targetRoom = room,
          statusText = "To ${room.shortName}",
        )
      }
    }
    return state.copy(
      characters = updatedChars,
      elevatorFloor = if (instantTravel) room.floor.toFloat() else state.elevatorFloor,
    )
  }

  data class StepResult(
    val state: GameState,
    val arrivedRoom: RoomId? = null,
  )

  fun stepCharacters(state: GameState, dtSeconds: Float): StepResult {
    var arrivedRoom: RoomId? = null
    var elevatorFloor = state.elevatorFloor

    val walkSpeed = 0.42f // fraction of building width per second
    val elevSpeed = 2.6f // floors per second

    val nextChars = state.characters.map { ch ->
      val tFloor = ch.targetFloor
      val tX = ch.targetXFraction
      if (tFloor == null || tX == null) {
        // NPCs pick a new patrol destination once idle
        if (ch.role != CharacterRole.PLAYER) {
          val patrolRooms = listOf(
            RoomId.RECEPTION,
            RoomId.DISTRIBUTOR,
            RoomId.ADVERTISING_AGENCY,
            RoomId.NEWSROOM,
            RoomId.PRODUCTION_STUDIO,
            RoomId.COMPETITOR_OFFICES,
            RoomId.BROADCAST_ENGINEERING,
          )
          val seed = ((state.time.totalHoursElapsed * 31 + state.time.minute + ch.id.hashCode()) and 0x7FFFFFFF)
          val nextRoom = patrolRooms[seed % patrolRooms.size]
          ch.copy(
            targetFloor = nextRoom.floor,
            targetXFraction = nextRoom.xFraction,
            statusText = nextRoom.shortName,
          )
        } else {
          ch
        }
      } else if (ch.currentFloor != tFloor) {
        // Need elevator: first walk horizontally to ELEVATOR_X
        if (!ch.inElevator && abs(ch.xFraction - ELEVATOR_X) > 0.02f) {
          val dir = (ELEVATOR_X - ch.xFraction).sign
          val step = (walkSpeed * dtSeconds).coerceAtMost(abs(ELEVATOR_X - ch.xFraction))
          ch.copy(
            xFraction = ch.xFraction + dir * step,
            facingRight = dir > 0f,
            walkPhase = (ch.walkPhase + dtSeconds * 9f) % 6.283f,
          )
        } else {
          // Ride elevator vertically
          val curY = ch.elevatorYFloor
          val diff = tFloor.toFloat() - curY
          if (abs(diff) <= elevSpeed * dtSeconds) {
            if (ch.role == CharacterRole.PLAYER) elevatorFloor = tFloor.toFloat()
            ch.copy(
              currentFloor = tFloor,
              xFraction = ELEVATOR_X,
              inElevator = false,
              elevatorYFloor = tFloor.toFloat(),
            )
          } else {
            val nextY = curY + diff.sign * elevSpeed * dtSeconds
            if (ch.role == CharacterRole.PLAYER) elevatorFloor = nextY
            ch.copy(
              xFraction = ELEVATOR_X,
              inElevator = true,
              elevatorYFloor = nextY,
            )
          }
        }
      } else {
        // On target floor: walk horizontally to tX
        val diffX = tX - ch.xFraction
        if (abs(diffX) <= walkSpeed * dtSeconds) {
          if (ch.role == CharacterRole.PLAYER && ch.targetRoom != null) {
            arrivedRoom = ch.targetRoom
          }
          ch.copy(
            xFraction = tX,
            targetFloor = null,
            targetXFraction = null,
            targetRoom = null,
            inElevator = false,
            walkPhase = 0f,
            statusText = if (ch.role == CharacterRole.PLAYER) "In Room" else ch.statusText,
          )
        } else {
          val dir = diffX.sign
          ch.copy(
            xFraction = ch.xFraction + dir * walkSpeed * dtSeconds,
            facingRight = dir > 0f,
            walkPhase = (ch.walkPhase + dtSeconds * 9f) % 6.283f,
          )
        }
      }
    }

    return StepResult(
      state = state.copy(characters = nextChars, elevatorFloor = elevatorFloor),
      arrivedRoom = arrivedRoom,
    )
  }
}
