package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "portfolio_photos")
data class PortfolioPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caption: String,
    val filter: String,
    val clothingStyle: String,
    val clothingColor: String,
    val clothingGloss: Float,
    val lightX: Float,
    val lightY: Float,
    val lightColorHex: String,
    val lightIntensity: Float,
    val timestamp: Long = System.currentTimeMillis(),
    val score: Int = 100, // Walk score or aesthetic match rating
    val serializedPose: String // Comma separated coordinates of joints
)
