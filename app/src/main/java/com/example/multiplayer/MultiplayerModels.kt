package com.example.multiplayer

import com.example.model.CombatAction

data class NetworkPlayerState(
    val playerId: String,
    val name: String,
    val bikeColor: Long,
    val z: Float,
    val x: Float,
    val speed: Float,
    val health: Float,
    val combatAction: CombatAction,
    val isWipedOut: Boolean,
    val isFinished: Boolean,
    val finishTime: Float = 0f
)

data class NetworkRoom(
    val roomCode: String,
    val hostId: String,
    val trackIndex: Int,
    val isRacing: Boolean = false,
    val players: MutableList<RoomLobbyPlayer> = mutableListOf()
)

data class RoomLobbyPlayer(
    val id: String,
    val name: String,
    val bikeName: String,
    val bikeColor: Long,
    var isReady: Boolean,
    val isHost: Boolean,
    val pingMs: Int = 38
)

data class NetworkCombatEvent(
    val attackerId: String,
    val targetId: String,
    val action: CombatAction,
    val damage: Float,
    val knockback: Float
)
