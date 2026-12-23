package com.turbogamebooster.storage

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val isManuallyAdded: Boolean = false
)

/** Réglages d'un jeu : Boost, Game Panel, Crosshair, priorité réseau. */
@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gamePackageName: String,
    val profileName: String,
    val boostCloseBackgroundApps: Boolean = true,
    val boostEnableDnd: Boolean = true,
    val gamePanelEnabled: Boolean = true,
    val crosshairEnabled: Boolean = false,
    val crosshairStyleId: String = "cross",
    val crosshairSizeDp: Int = 32,
    val crosshairOffsetX: Int = 0,
    val crosshairOffsetY: Int = 0,
    val bandwidthPriorityEnabled: Boolean = false
)

@Entity(tableName = "key_mapping_profiles")
data class KeyMappingProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gamePackageName: String,
    val profileName: String,
    val isActive: Boolean = false
)

/**
 * Un contrôle virtuel. controlType = "TAP" (une touche -> un appui) ou
 * "JOYSTICK" (4 touches -> glissement depuis le centre du joystick).
 * Les positions sont des fractions (0..1) de l'écran en mode paysage.
 */
@Entity(tableName = "key_mapping_controls")
data class KeyMappingControlEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyMappingProfileId: Long,
    val controlType: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Int = 56,
    val keyCode: Int = 0,
    val keyUp: Int = 0,
    val keyDown: Int = 0,
    val keyLeft: Int = 0,
    val keyRight: Int = 0,
    val sensitivity: Float = 1.0f
)
