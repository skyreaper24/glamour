package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PortfolioDatabase
import com.example.data.PortfolioPhoto
import com.example.data.PortfolioRepository
import com.example.physics.ModelPhysicsSimulation
import com.example.physics.PosePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Definition of clothing presets
data class OutfitPreset(
    val id: String,
    val name: String,
    val description: String,
    val defaultColorHex: String,
    val opacity: Float = 0.85f,
    val flowyGownLength: Int = 7 // Length of the physical gown strings (0 to 7)
)

class GlamourViewModel(application: Application) : AndroidViewModel(application) {
    private val database = PortfolioDatabase.getDatabase(application)
    private val repository = PortfolioRepository(database.portfolioDao())

    // Portfolio list from database
    val portfolioPhotos: StateFlow<List<PortfolioPhoto>> = repository.allPhotos
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current Active Tab
    private val _currentTab = MutableStateFlow(GlamourTab.SANDBOX)
    val currentTab: StateFlow<GlamourTab> = _currentTab.asStateFlow()

    // Physics Engine instance
    val simulation = ModelPhysicsSimulation()

    // Sandbox Controls & Settings
    private val _gravity = MutableStateFlow(0.35f)
    val gravity: StateFlow<Float> = _gravity.asStateFlow()

    private val _windStrength = MutableStateFlow(0.15f)
    val windStrength: StateFlow<Float> = _windStrength.asStateFlow()

    private val _windAngle = MutableStateFlow(0f) // Radians
    val windAngle: StateFlow<Float> = _windAngle.asStateFlow()

    private val _activePreset = MutableStateFlow(PosePreset.DEFAULT)
    val activePreset: StateFlow<PosePreset> = _activePreset.asStateFlow()

    // Wardrobe Closet states
    private val _selectedOutfit = MutableStateFlow(OUTFITS[0])
    val selectedOutfit: StateFlow<OutfitPreset> = _selectedOutfit.asStateFlow()

    private val _outfitColor = MutableStateFlow("#E91E63") // Vibrant Pink
    val outfitColor: StateFlow<String> = _outfitColor.asStateFlow()

    private val _outfitGloss = MutableStateFlow(0.7f) // Satin sheen
    val outfitGloss: StateFlow<Float> = _outfitGloss.asStateFlow()

    // Photography Studio Lighting states
    private val _lightX = MutableStateFlow(250f)
    val lightX: StateFlow<Float> = _lightX.asStateFlow()

    private val _lightY = MutableStateFlow(180f)
    val lightY: StateFlow<Float> = _lightY.asStateFlow()

    private val _lightIntensity = MutableStateFlow(0.8f)
    val lightIntensity: StateFlow<Float> = _lightIntensity.asStateFlow()

    private val _lightColor = MutableStateFlow("#FFFFFF") // Studio cold white
    val lightColor: StateFlow<String> = _lightColor.asStateFlow()

    private val _photoFilter = MutableStateFlow("Satin Glow")
    val photoFilter: StateFlow<String> = _photoFilter.asStateFlow()

    // Runway Walk Mini-game states
    private val _runwayDistance = MutableStateFlow(0f) // 0 to 100
    val runwayDistance: StateFlow<Float> = _runwayDistance.asStateFlow()

    private val _runwayTilt = MutableStateFlow(0f) // Balance angle: -1.0 to 1.0 (fall limit)
    val runwayTilt: StateFlow<Float> = _runwayTilt.asStateFlow()

    private val _runwayScore = MutableStateFlow(100)
    val runwayScore: StateFlow<Int> = _runwayScore.asStateFlow()

    private val _isWalkActive = MutableStateFlow(false)
    val isWalkActive: StateFlow<Boolean> = _isWalkActive.asStateFlow()

    private val _flashIntensity = MutableStateFlow(0f) // Paparazzi flash overlay opacity
    val flashIntensity: StateFlow<Float> = _flashIntensity.asStateFlow()

    private val _walkAlertMessage = MutableStateFlow("")
    val walkAlertMessage: StateFlow<String> = _walkAlertMessage.asStateFlow()

    private val _lastSavedId = MutableStateFlow<Long?>(null)
    val lastSavedId: StateFlow<Long?> = _lastSavedId.asStateFlow()

    companion object {
        val OUTFITS = listOf(
            OutfitPreset("gala_gown", "Red Carpet Gala Gown", "Flowing floor-length formal satin dress with full cloth physics.", "#E91E63", 0.9f, 7),
            OutfitPreset("mini_skirt", "Couture Metallic Mini-Dress", "Chic modern cut with highly reflective metallic sheen and dynamic sway.", "#FFD700", 0.95f, 4),
            OutfitPreset("cyber_suit", "Sleek Bodysuit & Silk Cape", "Sci-fi inspired skin-tight contour suit with elegant back cape physics.", "#2196F3", 0.85f, 6),
            OutfitPreset("swim_glam", "Luxury High-Waist Monokini", "High-fashion swimwear with gold strap accents, ideal for pose modeling.", "#00E5FF", 1.0f, 0)
        )

        val FILTERS = listOf(
            "None",
            "Satin Glow",
            "Vibrant Paparazzi",
            "Vintage Film",
            "Classic Noir",
            "Cyberpunk Neon"
        )

        val LIGHT_COLORS = listOf(
            "#FFFFFF" to "Studio White",
            "#FFE0B2" to "Sunset Warmth",
            "#E1BEE7" to "Lavender Glow",
            "#B2EBF2" to "Vogue Cyan",
            "#FF80AB" to "Bubblegum Pink"
        )
    }

    fun selectTab(tab: GlamourTab) {
        _currentTab.value = tab
        if (tab == GlamourTab.RUNWAY) {
            startRunwayWalk()
        } else {
            stopRunwayWalk()
        }
    }

    // Sandbox mutators
    fun setGravity(value: Float) {
        _gravity.value = value
    }

    fun setWindStrength(value: Float) {
        _windStrength.value = value
    }

    fun setWindAngle(value: Float) {
        _windAngle.value = value
    }

    fun setPosePreset(preset: PosePreset) {
        _activePreset.value = preset
        simulation.resetToPosePreset(preset)
    }

    // Wardrobe mutators
    fun selectOutfit(outfit: OutfitPreset) {
        _selectedOutfit.value = outfit
        _outfitColor.value = outfit.defaultColorHex
    }

    fun setOutfitColor(colorHex: String) {
        _outfitColor.value = colorHex
    }

    fun setOutfitGloss(value: Float) {
        _outfitGloss.value = value
    }

    // Lighting & Camera mutators
    fun updateLightPosition(x: Float, y: Float) {
        _lightX.value = x.coerceIn(0f, 500f)
        _lightY.value = y.coerceIn(0f, 600f)
    }

    fun setLightIntensity(value: Float) {
        _lightIntensity.value = value
    }

    fun setLightColor(colorHex: String) {
        _lightColor.value = colorHex
    }

    fun setPhotoFilter(filterName: String) {
        _photoFilter.value = filterName
    }

    // Capture Snapshot & Save to DB
    fun capturePhoto(caption: String) {
        viewModelScope.launch {
            // Serialize joint positions to string (id:x,y;id:x,y;...)
            val sb = java.lang.StringBuilder()
            for ((id, p) in simulation.particles) {
                sb.append("$id:${p.x}:${p.y};")
            }
            
            val newPhoto = PortfolioPhoto(
                caption = if (caption.isBlank()) "Glamour Capture ${System.currentTimeMillis() % 10000}" else caption,
                filter = _photoFilter.value,
                clothingStyle = _selectedOutfit.value.name,
                clothingColor = _outfitColor.value,
                clothingGloss = _outfitGloss.value,
                lightX = _lightX.value,
                lightY = _lightY.value,
                lightColorHex = _lightColor.value,
                lightIntensity = _lightIntensity.value,
                score = if (_currentTab.value == GlamourTab.RUNWAY) _runwayScore.value else 100,
                serializedPose = sb.toString()
            )
            
            val id = repository.insert(newPhoto)
            _lastSavedId.value = id
        }
    }

    fun deletePhoto(photoId: Long) {
        viewModelScope.launch {
            repository.deleteById(photoId)
        }
    }

    fun clearPortfolio() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }

    // Restore Pose from Portfolio
    fun loadPoseFromPhoto(photo: PortfolioPhoto) {
        viewModelScope.launch {
            try {
                // Find matching outfit preset
                val matchingOutfit = OUTFITS.find { it.name == photo.clothingStyle } ?: OUTFITS[0]
                _selectedOutfit.value = matchingOutfit
                _outfitColor.value = photo.clothingColor
                _outfitGloss.value = photo.clothingGloss
                
                // Restore lighting
                _lightX.value = photo.lightX
                _lightY.value = photo.lightY
                _lightColor.value = photo.lightColorHex
                _lightIntensity.value = photo.lightIntensity
                _photoFilter.value = photo.filter

                // Parse and set coordinates
                val pairs = photo.serializedPose.split(";")
                for (pair in pairs) {
                    if (pair.isBlank()) continue
                    val tokens = pair.split(":")
                    if (tokens.size == 3) {
                        val id = tokens[0].toIntOrNull()
                        val x = tokens[1].toFloatOrNull()
                        val y = tokens[2].toFloatOrNull()
                        if (id != null && x != null && y != null) {
                            val p = simulation.particles[id]
                            if (p != null) {
                                p.x = x
                                p.y = y
                                p.px = x
                                p.py = y
                            }
                        }
                    }
                }
                _currentTab.value = GlamourTab.SANDBOX
            } catch (e: Exception) {
                // Error parsing
            }
        }
    }

    // Runway Mini-game Game Loop helpers
    fun startRunwayWalk() {
        _runwayDistance.value = 0f
        _runwayTilt.value = 0f
        _runwayScore.value = 100
        _isWalkActive.value = true
        _walkAlertMessage.value = "Walk started! Drag the gravity bar or tap Left/Right stabilizers to keep her balanced!"
        simulation.resetToPosePreset(PosePreset.CATWALK_STRUT)
    }

    fun stopRunwayWalk() {
        _isWalkActive.value = false
    }

    fun applyBalanceTap(amount: Float) {
        if (!_isWalkActive.value) return
        _runwayTilt.value = (_runwayTilt.value + amount).coerceIn(-1f, 1f)
    }

    fun setBalanceTilt(value: Float) {
        if (!_isWalkActive.value) return
        _runwayTilt.value = value.coerceIn(-1f, 1f)
    }

    // Update runway mini-game logic tick (called every frame from the Compose side)
    fun updateRunwayTick(deltaTimeSec: Float) {
        if (!_isWalkActive.value) return

        // 1. Progress distance down runway
        val speedMultiplier = 3.5f // Progress speed
        val currentDist = _runwayDistance.value
        if (currentDist < 100f) {
            _runwayDistance.value = (currentDist + speedMultiplier * deltaTimeSec).coerceAtMost(100f)
        } else {
            // Reached the end! Showcase finale
            _isWalkActive.value = false
            _walkAlertMessage.value = "Fabulous! You reached the end of the runway with a Catwalk Score of ${_runwayScore.value}! Taking photo..."
            capturePhoto("Runway Strut Finale Score: ${_runwayScore.value}")
            return
        }

        // 2. Physics of balance tilt:
        // Gravity amplifies the tilt, pulling her down further if she leans
        val leanDirection = if (_runwayTilt.value > 0) 1f else -1f
        val gravityPull = _runwayTilt.value * _runwayTilt.value * 0.45f * leanDirection
        
        // Wind speed also blows her off balance
        val windForce = _windStrength.value * kotlin.math.cos(_windAngle.value) * 0.25f

        // Apply forces to current tilt
        val newTilt = _runwayTilt.value + (gravityPull + windForce) * deltaTimeSec * 8f
        _runwayTilt.value = newTilt.coerceIn(-1.5f, 1.5f)

        // 3. Deduct score if tilt is severe, or trigger fall
        val absTilt = kotlin.math.abs(_runwayTilt.value)
        if (absTilt > 0.95f) {
            // Extreme tilt, score drains quickly
            _runwayScore.value = (_runwayScore.value - 12 * deltaTimeSec.toInt().coerceAtLeast(1)).coerceAtLeast(10)
            _walkAlertMessage.value = "FALL RISK! She is losing balance! Adjust gravity bar!"
        } else if (absTilt > 0.45f) {
            _runwayScore.value = (_runwayScore.value - 2 * deltaTimeSec.toInt().coerceAtLeast(1)).coerceAtLeast(20)
            _walkAlertMessage.value = "Leaning too much. Stabilize her posture."
        } else {
            // Gain slight recovery if balanced
            if (_runwayScore.value < 100) {
                _runwayScore.value = (_runwayScore.value + 1).coerceAtMost(100)
            }
            if (_runwayDistance.value > 10f && _runwayDistance.value < 90f) {
                _walkAlertMessage.value = "Great balance! Paparazzi cameras are snapping!"
            }
        }

        // If she falls completely
        if (absTilt >= 1.4f) {
            _isWalkActive.value = false
            _runwayScore.value = (_runwayScore.value - 30).coerceAtLeast(5)
            _walkAlertMessage.value = "Oops! She fell on the runway! Resetting posture..."
            // Recover and continue with penalty
            viewModelScope.launch {
                kotlinx.coroutines.delay(2000)
                _runwayTilt.value = 0f
                _isWalkActive.value = true
            }
        }

        // 4. Random Paparazzi Flashes & Wind shifts
        if (Math.random() < 0.015) {
            // Pop a paparazzi flash!
            _flashIntensity.value = 0.85f
            // Push tilt slightly as she gets startled
            val startledPush = ((Math.random() - 0.5) * 0.4).toFloat()
            _runwayTilt.value = (_runwayTilt.value + startledPush).coerceIn(-1.2f, 1.2f)
        } else {
            // Decay flash intensity
            if (_flashIntensity.value > 0f) {
                _flashIntensity.value = (_flashIntensity.value - deltaTimeSec * 4f).coerceAtLeast(0f)
            }
        }
    }
}

enum class GlamourTab {
    SANDBOX,
    RUNWAY,
    WARDROBE,
    LIGHTING,
    PORTFOLIO
}
