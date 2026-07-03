package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PortfolioPhoto
import com.example.physics.ModelPhysicsSimulation
import com.example.physics.PosePreset
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

val EDITORIAL_GOLD = Color(0xFF9D8B70)
val EDITORIAL_BLACK = Color(0xFF0F0F0F)
val EDITORIAL_CARD = Color(0xFF1A1A1A)
val EDITORIAL_BORDER = Color(0xFF2D2D2D)

@Composable
fun GlamourApp(viewModel: GlamourViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    
    // UI states
    val gravity by viewModel.gravity.collectAsState()
    val windStrength by viewModel.windStrength.collectAsState()
    val windAngle by viewModel.windAngle.collectAsState()
    val activePreset by viewModel.activePreset.collectAsState()
    val selectedOutfit by viewModel.selectedOutfit.collectAsState()
    val outfitColorHex by viewModel.outfitColor.collectAsState()
    val outfitGloss by viewModel.outfitGloss.collectAsState()
    
    // Lighting & Camera
    val lightX by viewModel.lightX.collectAsState()
    val lightY by viewModel.lightY.collectAsState()
    val lightIntensity by viewModel.lightIntensity.collectAsState()
    val lightColorHex by viewModel.lightColor.collectAsState()
    val photoFilter by viewModel.photoFilter.collectAsState()
    
    // Runway Walk States
    val runwayDistance by viewModel.runwayDistance.collectAsState()
    val runwayTilt by viewModel.runwayTilt.collectAsState()
    val runwayScore by viewModel.runwayScore.collectAsState()
    val isWalkActive by viewModel.isWalkActive.collectAsState()
    val flashIntensity by viewModel.flashIntensity.collectAsState()
    val walkAlertMessage by viewModel.walkAlertMessage.collectAsState()
    val lastSavedId by viewModel.lastSavedId.collectAsState()

    // Trigger local simulation ticking at 60fps (approx 16ms per step)
    var tickTrigger by remember { mutableStateOf(0L) }
    LaunchedEffect(key1 = currentTab, key2 = isWalkActive) {
        while (true) {
            delay(16)
            tickTrigger++
            
            // Step standard simulation parameters
            viewModel.simulation.stepSimulation(
                gravity = gravity,
                windStrength = if (isWalkActive) windStrength + 0.1f else windStrength,
                windAngleRad = windAngle,
                iterations = 8
            )
            
            // Step mini-game runway tick if active
            if (isWalkActive) {
                viewModel.updateRunwayTick(0.016f)
            }
        }
    }

    // Capture dialog state
    var showCaptureDialog by remember { mutableStateOf(false) }
    var photoCaptionInput by remember { mutableStateOf("") }

    // Luxury Dark Editorial Theme Colors
    val darkGold = EDITORIAL_GOLD
    val matteBlack = EDITORIAL_BLACK
    val cardCharcoal = EDITORIAL_CARD
    val satinPink = Color(0xFFE91E63)
    val textLight = Color(0xFFE5E5E9)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_root_scaffold"),
        containerColor = matteBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(matteBlack)
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EXCLUSIVE PREVIEW",
                            color = darkGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = 3.sp
                        )
                        Text(
                            text = "Muse: Ultra Real",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.Serif,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    
                    IconButton(
                        onClick = {
                            showCaptureDialog = true
                            photoCaptionInput = ""
                        },
                        modifier = Modifier
                            .background(Color(0xFF1F1F1F), CircleShape)
                            .size(48.dp)
                            .testTag("snapshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture Outfit Snapshot",
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = "High-Fashion Physics Sandbox & Posing Studio",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                HorizontalDivider(
                    color = Color(0xFF2D2D2D),
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = matteBlack,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .navigationBarsPadding()
                    .border(1.dp, Color.DarkGray.copy(alpha = 0.3f), RoundedCornerShape(0.dp))
            ) {
                val tabs = listOf(
                    GlamourTab.SANDBOX to Icons.Outlined.AccessibilityNew,
                    GlamourTab.RUNWAY to Icons.Outlined.DirectionsRun,
                    GlamourTab.WARDROBE to Icons.Outlined.Style,
                    GlamourTab.LIGHTING to Icons.Outlined.Lightbulb,
                    GlamourTab.PORTFOLIO to Icons.Outlined.PhotoLibrary
                )
                
                tabs.forEach { (tab, icon) ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.name,
                                tint = if (currentTab == tab) Color.Black else Color.LightGray
                            )
                        },
                        label = {
                            Text(
                                text = tab.name,
                                color = if (currentTab == tab) darkGold else Color.Gray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = darkGold
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(matteBlack)
        ) {
            // Screen split: Upper 55% is interactive physics studio canvas, Lower 45% is control deck
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .border(BorderStroke(1.dp, Color(0xFF2D2D2D)), RoundedCornerShape(40.dp))
                    .background(Color(0xFF1A1A1A))
            ) {
                // Background photography draft gridlines
                PhotographyStudioGrid(modifier = Modifier.fillMaxSize())

                // Real-time Physics Canvas
                ModelPhysicsCanvas(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    tick = tickTrigger
                )

                // Spotlight focus glow indicator
                SpotlightGlowOverlay(
                    lightX = lightX,
                    lightY = lightY,
                    intensity = lightIntensity,
                    colorHex = lightColorHex,
                    modifier = Modifier.fillMaxSize()
                )

                // Photographic Filters applied in real-time on Canvas
                FilterColorGradingOverlay(
                    filter = photoFilter,
                    modifier = Modifier.fillMaxSize()
                )

                // Flash Sparkles for Paparazzi overlay
                PaparazziFlashOverlay(
                    flashIntensity = flashIntensity,
                    modifier = Modifier.fillMaxSize()
                )

                // Overlay information panel (wind, score, physics telemetry)
                TelemetryOverlay(
                    viewModel = viewModel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )

                // Mini-game HUD overlay (Distance meter, Balance tilt bar)
                if (currentTab == GlamourTab.RUNWAY) {
                    RunwayHUD(
                        runwayDistance = runwayDistance,
                        runwayTilt = runwayTilt,
                        runwayScore = runwayScore,
                        isWalkActive = isWalkActive,
                        alertMessage = walkAlertMessage,
                        onStabilize = { amount -> viewModel.applyBalanceTap(amount) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Lower 45% - Control Deck based on selected tab
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .border(
                        1.dp,
                        Color.DarkGray.copy(alpha = 0.4f),
                        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = cardCharcoal)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    when (currentTab) {
                        GlamourTab.SANDBOX -> SandboxControlsDeck(viewModel)
                        GlamourTab.RUNWAY -> RunwayControlsDeck(viewModel)
                        GlamourTab.WARDROBE -> WardrobeControlsDeck(viewModel)
                        GlamourTab.LIGHTING -> LightingControlsDeck(viewModel)
                        GlamourTab.PORTFOLIO -> PortfolioGalleryDeck(viewModel)
                    }
                }
            }
        }
    }

    // Capture Photo Dialog
    if (showCaptureDialog) {
        AlertDialog(
            onDismissRequest = { showCaptureDialog = false },
            title = {
                Text(
                    text = "Glamour Photo Capture",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Enter a magazine caption or credit for this custom pose and outfit design.",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = photoCaptionInput,
                        onValueChange = { photoCaptionInput = it },
                        placeholder = { Text("e.g. Satin Golden Hour", color = Color.Gray) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("caption_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = darkGold,
                            unfocusedBorderColor = Color.DarkGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.capturePhoto(photoCaptionInput)
                        showCaptureDialog = false
                        Toast.makeText(context, "Photoshoot saved to portfolio!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = darkGold)
                ) {
                    Text("Save to Portfolio", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCaptureDialog = false }) {
                    Text("Cancel", color = Color.LightGray)
                }
            },
            containerColor = cardCharcoal
        )
    }
}

// 1. Background Gridlines for high-fashion blueprint / draft look
@Composable
fun PhotographyStudioGrid(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1f
        val color = Color.DarkGray.copy(alpha = 0.2f)
        
        // Vertical lines
        val stepX = size.width / 10
        for (i in 1..9) {
            val x = i * stepX
            drawLine(
                color = color,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokeWidth
            )
        }
        
        // Horizontal lines
        val stepY = size.height / 10
        for (i in 1..9) {
            val y = i * stepY
            drawLine(
                color = color,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth
            )
        }

        // Concentric modeling safety circles in center
        drawCircle(
            color = color.copy(alpha = 0.12f),
            radius = size.width * 0.35f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
        )
    }
}

// 2. Real-time Model Render Canvas
@Composable
fun ModelPhysicsCanvas(
    viewModel: GlamourViewModel,
    modifier: Modifier = Modifier,
    tick: Long
) {
    val selectedOutfit by viewModel.selectedOutfit.collectAsState()
    val outfitColorHex by viewModel.outfitColor.collectAsState()
    val outfitGloss by viewModel.outfitGloss.collectAsState()
    val lightX by viewModel.lightX.collectAsState()
    val lightY by viewModel.lightY.collectAsState()
    val lightIntensity by viewModel.lightIntensity.collectAsState()
    val lightColorHex by viewModel.lightColor.collectAsState()
    
    val model = viewModel.simulation
    var activeDraggingId by remember { mutableStateOf<Int?>(null) }
    
    val context = LocalContext.current

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        // Find closest interactive joint to drag within range
                        var closestId: Int? = null
                        var minDist = 45f * density // 45dp hit test radius
                        
                        for (joint in ModelPhysicsSimulation.JOINTS) {
                            if (!joint.isInteractive) continue
                            val p = model.particles[joint.id] ?: continue
                            val dx = startOffset.x - p.x
                            val dy = startOffset.y - p.y
                            val dist = sqrt(dx*dx + dy*dy)
                            if (dist < minDist) {
                                minDist = dist
                                closestId = joint.id
                            }
                        }
                        
                        activeDraggingId = closestId
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        activeDraggingId?.let { id ->
                            // Scale/translate offset to absolute canvas
                            val p = model.particles[id] ?: return@let
                            val targetX = (p.x + dragAmount.x).coerceIn(20f, size.width - 20f)
                            val targetY = (p.y + dragAmount.y).coerceIn(20f, size.height - 20f)
                            model.dragJoint(id, targetX, targetY)
                        }
                    },
                    onDragEnd = {
                        activeDraggingId?.let { id ->
                            model.releaseJoint(id)
                        }
                        activeDraggingId = null
                    },
                    onDragCancel = {
                        activeDraggingId?.let { id ->
                            model.releaseJoint(id)
                        }
                        activeDraggingId = null
                    }
                )
            }
    ) {
        val drawScaleX = 1f
        val drawScaleY = 1f

        // Convert hex color to compose Color
        val outfitColor = Color(android.graphics.Color.parseColor(outfitColorHex))
        val parsedLightColor = Color(android.graphics.Color.parseColor(lightColorHex))
        
        // --- 1. DRAW BODY SKIN SHAPES WITH HIGHLIGHTS ---
        val jointsList = ModelPhysicsSimulation.JOINTS
        val particles = model.particles
        
        // Define skin tone color based on luxury warm champagne tone
        val baseSkinColor = Color(0xFFE8D3B9)
        val satinPink = Color(0xFFE91E63)
        
        // Render limbs with skeletal depth strokes
        fun drawLimb(fromId: Int, toId: Int, thickness: Float) {
            val p1 = particles[fromId] ?: return
            val p2 = particles[toId] ?: return
            
            // Highlight shader based on spotlight direction
            val midX = (p1.x + p2.x) / 2f
            val midY = (p1.y + p2.y) / 2f
            val dxToLight = lightX - midX
            val dyToLight = lightY - midY
            val distToLight = sqrt(dxToLight*dxToLight + dyToLight*dyToLight).coerceAtLeast(1f)
            
            // Specular sheen calculation
            val lightIntensityFactor = (1f - (distToLight / 600f)).coerceIn(0.1f, 1f) * lightIntensity
            val shadedSkin = lerpColor(baseSkinColor, parsedLightColor, lightIntensityFactor * 0.4f)
            
            drawLine(
                color = shadedSkin,
                start = Offset(p1.x, p1.y),
                end = Offset(p2.x, p2.y),
                strokeWidth = thickness,
                cap = StrokeCap.Round
            )
        }

        // Draw Legs (L and R Thigh/Shin)
        drawLimb(ModelPhysicsSimulation.HIP_L, ModelPhysicsSimulation.KNEE_L, 22f)
        drawLimb(ModelPhysicsSimulation.HIP_R, ModelPhysicsSimulation.KNEE_R, 22f)
        drawLimb(ModelPhysicsSimulation.KNEE_L, ModelPhysicsSimulation.FOOT_L, 16f)
        drawLimb(ModelPhysicsSimulation.KNEE_R, ModelPhysicsSimulation.FOOT_R, 16f)

        // Draw Torso
        val spine = particles[ModelPhysicsSimulation.SPINE]
        val hips = particles[ModelPhysicsSimulation.HIPS]
        val neck = particles[ModelPhysicsSimulation.NECK]
        if (spine != null && hips != null && neck != null) {
            // Torso is drawn as a beautiful mannequin hourglass contour
            val path = Path().apply {
                moveTo(neck.x - 22f, neck.y)
                lineTo(neck.x + 22f, neck.y)
                quadraticTo(spine.x + 16f, spine.y, hips.x + 24f, hips.y)
                lineTo(hips.x - 24f, hips.y)
                quadraticTo(spine.x - 16f, spine.y, neck.x - 22f, neck.y)
                close()
            }
            
            // Base fill with light specular overlay
            drawPath(path, color = baseSkinColor)
            val lightDx = lightX - spine.x
            val lightDy = lightY - spine.y
            val lightDist = sqrt(lightDx*lightDx + lightDy*lightDy).coerceAtLeast(1f)
            val torsoHighlight = (1f - (lightDist / 500f)).coerceIn(0f, 1f) * lightIntensity * 0.35f
            
            drawPath(
                path = path,
                color = parsedLightColor.copy(alpha = torsoHighlight),
                style = Stroke(width = 4f)
            )
        }

        // Draw Arms (Shoulder/Elbow/Hand)
        drawLimb(ModelPhysicsSimulation.SHOULDER_L, ModelPhysicsSimulation.ELBOW_L, 14f)
        drawLimb(ModelPhysicsSimulation.SHOULDER_R, ModelPhysicsSimulation.ELBOW_R, 14f)
        drawLimb(ModelPhysicsSimulation.ELBOW_L, ModelPhysicsSimulation.HAND_L, 11f)
        drawLimb(ModelPhysicsSimulation.ELBOW_R, ModelPhysicsSimulation.HAND_R, 11f)

        // Draw Neck
        drawLimb(ModelPhysicsSimulation.NECK, ModelPhysicsSimulation.HEAD, 15f)

        // --- 2. DRAW LUXURY PHYSICS COUTURE CLOTHING ---
        // Gown strings drape overlay
        if (selectedOutfit.id == "gala_gown" || selectedOutfit.id == "cyber_suit") {
            // Draw flowing satin dress/cape mesh using particles
            for (g in 0 until model.gownStrands.size - 1) {
                val strandA = model.gownStrands[g]
                val strandB = model.gownStrands[g + 1]
                
                // Form quad strip polygons between fabric strands
                for (i in 0 until (selectedOutfit.flowyGownLength).coerceAtMost(strandA.size - 1)) {
                    val pA1 = strandA[i]
                    val pA2 = strandA[i+1]
                    val pB1 = strandB[i]
                    val pB2 = strandB[i+1]
                    
                    val path = Path().apply {
                        moveTo(pA1.x, pA1.y)
                        lineTo(pB1.x, pB1.y)
                        lineTo(pB2.x, pB2.y)
                        lineTo(pA2.x, pA2.y)
                        close()
                    }
                    
                    // Create glossy gradient shading based on gloss sheen and spotlight position
                    val meshMidX = (pA1.x + pB2.x) / 2f
                    val meshMidY = (pA1.y + pB2.y) / 2f
                    val dX = lightX - meshMidX
                    val dY = lightY - meshMidY
                    val dist = sqrt(dX*dX + dY*dY).coerceAtLeast(1f)
                    
                    // Specular sheen calculation
                    val factor = (1f - (dist / 550f)).coerceIn(0.1f, 1.0f)
                    val reflectionHighlight = factor * outfitGloss * lightIntensity
                    
                    val fabricColor = lerpColor(outfitColor, parsedLightColor, reflectionHighlight * 0.7f)
                    
                    drawPath(
                        path = path,
                        color = fabricColor.copy(alpha = selectedOutfit.opacity),
                        style = Fill
                    )
                }
            }
        } else if (selectedOutfit.id == "mini_skirt") {
            // Render short chic structure skirt on top of body
            val hL = particles[ModelPhysicsSimulation.HIP_L]!!
            val hR = particles[ModelPhysicsSimulation.HIP_R]!!
            val hips = particles[ModelPhysicsSimulation.HIPS]!!
            
            // Swing hanging strands of fabric slightly shorter
            for (g in 0 until model.gownStrands.size - 1) {
                val strandA = model.gownStrands[g]
                val strandB = model.gownStrands[g + 1]
                
                // Form shorter elegant panels
                for (i in 0 until 4) {
                    val pA1 = strandA[i]
                    val pA2 = strandA[i+1]
                    val pB1 = strandB[i]
                    val pB2 = strandB[i+1]
                    
                    val path = Path().apply {
                        moveTo(pA1.x, pA1.y)
                        lineTo(pB1.x, pB1.y)
                        lineTo(pB2.x, pB2.y)
                        lineTo(pA2.x, pA2.y)
                        close()
                    }
                    val meshMidX = (pA1.x + pB2.x) / 2f
                    val meshMidY = (pA1.y + pB2.y) / 2f
                    val dist = sqrt((lightX - meshMidX).let { it*it } + (lightY - meshMidY).let { it*it }).coerceAtLeast(1f)
                    val factor = (1f - (dist / 500f)).coerceIn(0.1f, 1.0f)
                    val metallicGloss = factor * outfitGloss * lightIntensity
                    
                    // Super shiny silver metallic flare
                    val shinyColor = lerpColor(outfitColor, parsedLightColor, metallicGloss * 0.9f)
                    drawPath(path, color = shinyColor, style = Fill)
                }
            }
        }
        
        // Swimwear monokini/corset layer
        if (selectedOutfit.id == "swim_glam") {
            // Minimalist luxury swimsuit silhouette
            val spineP = particles[ModelPhysicsSimulation.SPINE]!!
            val hipsP = particles[ModelPhysicsSimulation.HIPS]!!
            val neckP = particles[ModelPhysicsSimulation.NECK]!!
            
            val path = Path().apply {
                moveTo(neckP.x - 14f, neckP.y + 12f)
                lineTo(neckP.x + 14f, neckP.y + 12f)
                quadraticTo(spineP.x + 18f, spineP.y, hipsP.x + 20f, hipsP.y - 10f)
                lineTo(hipsP.x + 12f, hipsP.y + 15f)
                lineTo(hipsP.x - 12f, hipsP.y + 15f)
                lineTo(hipsP.x - 20f, hipsP.y - 10f)
                quadraticTo(spineP.x - 18f, spineP.y, neckP.x - 14f, neckP.y + 12f)
                close()
            }
            drawPath(path, color = outfitColor)
            
            // Golden belt chain accent
            drawLine(
                color = Color(0xFFD4AF37),
                start = Offset(hipsP.x - 21f, hipsP.y - 8f),
                end = Offset(hipsP.x + 21f, hipsP.y - 8f),
                strokeWidth = 3f
            )
        } else {
            // Draw matching fashion top corset for Gala/Mini/Cape outfits
            val spineP = particles[ModelPhysicsSimulation.SPINE]!!
            val neckP = particles[ModelPhysicsSimulation.NECK]!!
            val hipsP = particles[ModelPhysicsSimulation.HIPS]!!
            val shL = particles[ModelPhysicsSimulation.SHOULDER_L]!!
            val shR = particles[ModelPhysicsSimulation.SHOULDER_R]!!
            
            val path = Path().apply {
                moveTo(shL.x + 5f, shL.y + 5f)
                lineTo(shR.x - 5f, shR.y + 5f)
                lineTo(spineP.x + 15f, spineP.y + 10f)
                lineTo(spineP.x - 15f, spineP.y + 10f)
                close()
            }
            
            // Soft gloss top
            val midX = spineP.x
            val midY = spineP.y
            val dist = sqrt((lightX - midX).let { it*it } + (lightY - midY).let { it*it }).coerceAtLeast(1f)
            val highlight = (1f - (dist / 500f)).coerceIn(0f, 1f) * outfitGloss * lightIntensity * 0.6f
            
            drawPath(path, color = lerpColor(outfitColor, parsedLightColor, highlight))
        }

        // --- 3. DRAW LUSH FLOWING COUTURE HAIR ---
        // Render hair waves with high density curves
        val hairColor = Color(0xFF1E140F) // Sleek dark brunette locks
        for (strand in model.hairStrands) {
            val path = Path()
            if (strand.isNotEmpty()) {
                path.moveTo(strand[0].x, strand[0].y)
                for (i in 1 until strand.size) {
                    val p = strand[i]
                    // Create curvy waves
                    val prev = strand[i-1]
                    val cxPoint = (prev.x + p.x) / 2f
                    val cyPoint = (prev.y + p.y) / 2f
                    path.quadraticTo(prev.x, prev.y, cxPoint, cyPoint)
                }
                
                // Draw thick wavy hair bundle
                drawPath(
                    path = path,
                    color = hairColor,
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Highlights on hair locks
                drawPath(
                    path = path,
                    color = parsedLightColor.copy(alpha = 0.15f * lightIntensity),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
        }

        // --- 4. DRAW FACE & MODEL HEAD ---
        val head = particles[ModelPhysicsSimulation.HEAD]!!
        val neckP = particles[ModelPhysicsSimulation.NECK]!!
        
        // Tilt direction of the face
        val dx = head.x - neckP.x
        val dy = head.y - neckP.y
        val angleRad = kotlin.math.atan2(dx, dy)
        
        // Draw head oval with lighting gradient
        drawCircle(
            color = baseSkinColor,
            radius = 24f,
            center = Offset(head.x, head.y)
        )
        
        // Stylish editorial sunglasses / dark eyes (glamorous visual accent)
        withTransform({
            rotate(degrees = -Math.toDegrees(angleRad.toDouble()).toFloat(), pivot = Offset(head.x, head.y))
        }) {
            // Elegant dark fashion shades
            drawRoundRect(
                color = Color(0xFF0F0F12),
                size = Size(26f, 8f),
                topLeft = Offset(head.x - 13f, head.y - 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Sleek rose pink couture lipstick
            drawRoundRect(
                color = satinPink,
                size = Size(10f, 4f),
                topLeft = Offset(head.x - 5f, head.y + 10f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        // --- 5. DRAW GOLD INTERACTIVE HANDLE PINS ---
        for (joint in jointsList) {
            if (!joint.isInteractive) continue
            val p = particles[joint.id] ?: continue
            val isBeingDragged = activeDraggingId == joint.id
            
            // Draw subtle high-contrast golden target handles for drag control
            drawCircle(
                color = if (isBeingDragged) Color(0xFFFFF2AF) else Color(0xFFD4AF37),
                radius = joint.relativeSize * 0.8f,
                center = Offset(p.x, p.y),
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = if (isBeingDragged) satinPink else Color(0xFFD4AF37).copy(alpha = 0.35f),
                radius = joint.relativeSize * 0.4f,
                center = Offset(p.x, p.y),
                style = Fill
            )
        }
    }
}

// 3. Dynamic Studio spotlight glow beam overlay drawing
@Composable
fun SpotlightGlowOverlay(
    lightX: Float,
    lightY: Float,
    intensity: Float,
    colorHex: String,
    modifier: Modifier = Modifier
) {
    val lightColor = Color(android.graphics.Color.parseColor(colorHex))
    Canvas(modifier = modifier) {
        // Draw a soft radial light beam centering from light source, dissipating outwards
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lightColor.copy(alpha = 0.18f * intensity),
                    lightColor.copy(alpha = 0.05f * intensity),
                    Color.Transparent
                ),
                center = Offset(lightX, lightY),
                radius = size.width * 0.45f
            ),
            radius = size.width * 0.45f,
            center = Offset(lightX, lightY)
        )
        
        // Small bulb source icon glow
        drawCircle(
            color = lightColor.copy(alpha = 0.6f * intensity),
            radius = 12f,
            center = Offset(lightX, lightY)
        )
        drawCircle(
            color = Color.White,
            radius = 6f,
            center = Offset(lightX, lightY)
        )
        drawCircle(
            color = lightColor,
            radius = 18f,
            center = Offset(lightX, lightY),
            style = Stroke(width = 2f)
        )
    }
}

// 4. Color Grading Camera Filters Overlay
@Composable
fun FilterColorGradingOverlay(
    filter: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .drawBehind {
                when (filter) {
                    "Satin Glow" -> {
                        // Ambient warm high-fashion satin sheen glow
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFE91E63).copy(alpha = 0.04f),
                                    Color(0xFFD4AF37).copy(alpha = 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                    "Vibrant Paparazzi" -> {
                        // High exposure crisp contrast
                        drawRect(
                            color = Color.White.copy(alpha = 0.02f)
                        )
                    }
                    "Vintage Film" -> {
                        // Warm sepia cinematic hue
                        drawRect(
                            color = Color(0xFF5D4037).copy(alpha = 0.08f)
                        )
                    }
                    "Classic Noir" -> {
                        // Clean monochrome look: Since canvas is drawn colorfully, we can lay a desaturation filter
                        drawRect(
                            color = Color(0xFF303030).copy(alpha = 0.12f),
                            blendMode = BlendMode.Saturation
                        )
                    }
                    "Cyberpunk Neon" -> {
                        // Electric magenta cyan glow
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF00E5FF).copy(alpha = 0.08f),
                                    Color(0xFFE040FB).copy(alpha = 0.06f)
                                ),
                                center = Offset(size.width, 0f),
                                radius = size.height * 0.8f
                            )
                        )
                    }
                }
            }
    )
}

// 5. Paparazzi Flash Overlays
@Composable
fun PaparazziFlashOverlay(
    flashIntensity: Float,
    modifier: Modifier = Modifier
) {
    if (flashIntensity > 0f) {
        Box(
            modifier = modifier
                .background(Color.White.copy(alpha = flashIntensity))
        )
    }
}

// 6. Telemetry display showing active environmental variables
@Composable
fun TelemetryOverlay(
    viewModel: GlamourViewModel,
    modifier: Modifier = Modifier
) {
    val gravity by viewModel.gravity.collectAsState()
    val windStrength by viewModel.windStrength.collectAsState()
    val windAngle by viewModel.windAngle.collectAsState()
    val activeOutfit by viewModel.selectedOutfit.collectAsState()
    
    Card(
        modifier = modifier.alpha(0.8f),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, Color.DarkGray)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = "STUDIO ENGINE STATUS",
                color = EDITORIAL_GOLD,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            TelemetryRow("GRAVITY PHYSICS", String.format("%.2f m/s²", gravity * 9.8f))
            TelemetryRow("WIND VECTOR", String.format("%.2f km/h", windStrength * 45f))
            TelemetryRow("WIND DIRECTION", "${(Math.toDegrees(windAngle.toDouble()).toInt() + 360) % 360}°")
            TelemetryRow("FABRIC TYPE", activeOutfit.name.take(15) + "...")
        }
    }
}

@Composable
fun TelemetryRow(label: String, value: String) {
    Row(
        modifier = Modifier.widthIn(max = 180.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = value, color = Color.LightGray, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

// 7. Runway mini-game HUD
@Composable
fun RunwayHUD(
    runwayDistance: Float,
    runwayTilt: Float,
    runwayScore: Int,
    isWalkActive: Boolean,
    alertMessage: String,
    onStabilize: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.DarkGray)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Runway progress indicator
                Column {
                    Text("WALK PROGRESS", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("${runwayDistance.toInt()}% Down Runway", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                
                // Score metric
                Column(horizontalAlignment = Alignment.End) {
                    Text("CATWALK SCORE", color = EDITORIAL_GOLD, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("$runwayScore / 100", color = if (runwayScore > 80) Color.Green else if (runwayScore > 50) Color.Yellow else Color.Red, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { runwayDistance / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = EDITORIAL_GOLD,
                trackColor = Color.DarkGray
            )

            // Balance tilt physical visualizer
            Text(
                text = "POSTURE BALANCE BALANCE",
                color = Color.LightGray,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(Color.DarkGray.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp)
            ) {
                // Dead center zone marker
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(Color.Gray)
                        .align(Alignment.Center)
                )

                // Drifting balance pointer
                val tiltXMultiplier = 0.5f // Scale tilt display
                val bias = runwayTilt.coerceIn(-1.5f, 1.5f)
                
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            if (abs(bias) > 0.95f) Color.Red else if (abs(bias) > 0.45f) Color.Yellow else Color.Green,
                            CircleShape
                        )
                        .align(BiasAlignment(bias, 0f))
                )
            }

            // Real-time notification/instruction ticker
            Text(
                text = alertMessage,
                color = if (alertMessage.contains("FALL")) Color.Red else if (alertMessage.contains("FALL")) Color.Yellow else Color.LightGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Stabilization quick triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { onStabilize(-0.15f) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                        .testTag("stabilize_left_button")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Lean Left")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Push Left", fontSize = 11.sp)
                }

                Button(
                    onClick = { onStabilize(0.15f) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                        .testTag("stabilize_right_button")
                ) {
                    Text("Push Right", fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowForward, contentDescription = "Lean Right")
                }
            }
        }
    }
}

// 8. Sandbox Controls Deck (Tab 1)
@Composable
fun SandboxControlsDeck(viewModel: GlamourViewModel) {
    val gravity by viewModel.gravity.collectAsState()
    val windStrength by viewModel.windStrength.collectAsState()
    val activePreset by viewModel.activePreset.collectAsState()
    
    Text(
        text = "MODEL RAGDOLL PHYSICS",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
    Text(
        text = "Drag the golden joint rings to style the model. Adjust physical constant variables below.",
        color = Color.Gray,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 12.dp)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Gravity Slider
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Gravity Speed:", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.width(90.dp))
            Slider(
                value = gravity,
                onValueChange = { viewModel.setGravity(it) },
                valueRange = 0f..0.8f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gravity_slider"),
                colors = SliderDefaults.colors(thumbColor = EDITORIAL_GOLD, activeTrackColor = EDITORIAL_GOLD)
            )
            Text(String.format("%.1f", gravity * 10f), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        }

        // Wind Slider
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Wind Speed:", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.width(90.dp))
            Slider(
                value = windStrength,
                onValueChange = { viewModel.setWindStrength(it) },
                valueRange = 0f..0.7f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wind_slider"),
                colors = SliderDefaults.colors(thumbColor = EDITORIAL_GOLD, activeTrackColor = EDITORIAL_GOLD)
            )
            Text(String.format("%.1f", windStrength * 10f), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pose Presets Section
        Text("Quick Posing Presets:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf(
                PosePreset.DEFAULT to "Standing",
                PosePreset.GLAMOUR_HAND_ON_HIP to "Sassy",
                PosePreset.COUTURE_LEAN to "Editorial",
                PosePreset.SITTING_VIP to "VIP Lounge"
            )

            presets.forEach { (preset, label) ->
                val selected = activePreset == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) EDITORIAL_GOLD else Color.DarkGray.copy(alpha = 0.5f))
                        .clickable { viewModel.setPosePreset(preset) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// 9. Runway Walk Mini-game controls (Tab 2)
@Composable
fun RunwayControlsDeck(viewModel: GlamourViewModel) {
    val isWalkActive by viewModel.isWalkActive.collectAsState()
    val runwayDistance by viewModel.runwayDistance.collectAsState()
    val runwayScore by viewModel.runwayScore.collectAsState()
    val runwayTilt by viewModel.runwayTilt.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isWalkActive) {
            Text(
                text = "FASHION RUNWAY BALANCING",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Challenge your physics balancing reflexes! Keep the runway model balanced on high heels while paparazzi flash cameras startle her and heavy winds drift her posture.",
                color = Color.Gray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (runwayDistance >= 100f) {
                Text(
                    text = "Previous Score: $runwayScore / 100! Superb Catwalk!",
                    color = Color.Green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
                onClick = { viewModel.startRunwayWalk() },
                colors = ButtonDefaults.buttonColors(containerColor = EDITORIAL_GOLD),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(48.dp)
                    .testTag("start_walk_button")
            ) {
                Icon(Icons.Default.DirectionsRun, contentDescription = "Start Walk", tint = Color.Black)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start Walk Strut Walk",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        } else {
            // Live Interactive Walk Physics Slider for absolute control
            Text(
                text = "DRAG GRAVITY STABILIZER",
                color = EDITORIAL_GOLD,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Slide to oppose gravity pulling force in real-time!",
                color = Color.Gray,
                fontSize = 10.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            Slider(
                value = runwayTilt,
                onValueChange = { viewModel.setBalanceTilt(it) },
                valueRange = -1.2f..1.2f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gravity_tilt_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = EDITORIAL_GOLD,
                    inactiveTrackColor = Color.DarkGray
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Leaning Left", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Text("Postured Balanced", color = EDITORIAL_GOLD, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text("Leaning Right", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.stopRunwayWalk() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                modifier = Modifier.testTag("abort_walk_button")
            ) {
                Text("Abort Show", color = Color.White)
            }
        }
    }
}

// 10. Wardrobe controls (Tab 3)
@Composable
fun WardrobeControlsDeck(viewModel: GlamourViewModel) {
    val selectedOutfit by viewModel.selectedOutfit.collectAsState()
    val outfitColor by viewModel.outfitColor.collectAsState()
    val outfitGloss by viewModel.outfitGloss.collectAsState()

    Text(
        text = "COUTURE ATELIER WARDROBE",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Dress your model with premium safe outfits. Modify fabric hues and metallic reflections.",
        color = Color.Gray,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 12.dp)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Outfit Selector list
        Text("Select Outfit Style:", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlamourViewModel.OUTFITS.forEach { outfit ->
                val selected = selectedOutfit.id == outfit.id
                Card(
                    modifier = Modifier
                        .width(130.dp)
                        .height(85.dp)
                        .clickable { viewModel.selectOutfit(outfit) }
                        .border(
                            1.5.dp,
                            if (selected) EDITORIAL_GOLD else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) Color.DarkGray else Color.DarkGray.copy(alpha = 0.4f)
                    )
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(outfit.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(outfit.description, color = Color.LightGray, fontSize = 8.sp, maxLines = 3)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Fabric color custom picker row
        Text("Fabric Hue / Tint Color:", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val colors = listOf(
                "#E91E63" to "Rose",
                "#FFD700" to "Gold",
                "#2196F3" to "Azure",
                "#00FF87" to "Lime",
                "#9C27B0" to "Grape",
                "#FFFFFF" to "White",
                "#000000" to "Noir"
            )

            colors.forEach { (hex, name) ->
                val active = outfitColor.uppercase() == hex.uppercase()
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(hex)))
                        .border(
                            2.dp,
                            if (active) Color.White else Color.Transparent,
                            CircleShape
                        )
                        .clickable { viewModel.setOutfitColor(hex) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sheen Gloss Factor Slider
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fabric Specular Sheen:", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.width(130.dp))
            Slider(
                value = outfitGloss,
                onValueChange = { viewModel.setOutfitGloss(it) },
                valueRange = 0f..1f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gloss_slider"),
                colors = SliderDefaults.colors(thumbColor = EDITORIAL_GOLD, activeTrackColor = EDITORIAL_GOLD)
            )
            Text(String.format("%d%%", (outfitGloss * 100).toInt()), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
        }
    }
}

// 11. Studio Lighting and Filters deck (Tab 4)
@Composable
fun LightingControlsDeck(viewModel: GlamourViewModel) {
    val lightIntensity by viewModel.lightIntensity.collectAsState()
    val lightColorHex by viewModel.lightColor.collectAsState()
    val photoFilter by viewModel.photoFilter.collectAsState()

    Text(
        text = "PRO PHOTOGRAPHY STUDIO LIGHTS",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Reposition studio lights by touching / moving spotlight bulbs. Adjust intensity below.",
        color = Color.Gray,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 12.dp)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        // Spotlight Color Selector
        Text("Spotlight Hue Color:", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlamourViewModel.LIGHT_COLORS.forEach { (hex, name) ->
                val active = lightColorHex.uppercase() == hex.uppercase()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) EDITORIAL_GOLD else Color.DarkGray.copy(alpha = 0.5f))
                        .border(1.dp, Color(android.graphics.Color.parseColor(hex)), RoundedCornerShape(6.dp))
                        .clickable { viewModel.setLightColor(hex) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, color = if (active) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Spotlight Intensity
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Light Intensity:", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.width(100.dp))
            Slider(
                value = lightIntensity,
                onValueChange = { viewModel.setLightIntensity(it) },
                valueRange = 0.2f..1.5f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("light_intensity_slider"),
                colors = SliderDefaults.colors(thumbColor = EDITORIAL_GOLD, activeTrackColor = EDITORIAL_GOLD)
            )
            Text(String.format("%.1f", lightIntensity), color = Color.White, fontSize = 12.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Photographic Lens Filters Selector
        Text("Aesthetic Lens Filters:", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(GlamourViewModel.FILTERS) { filter ->
                val active = photoFilter == filter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) EDITORIAL_GOLD else Color.DarkGray.copy(alpha = 0.4f))
                        .clickable { viewModel.setPhotoFilter(filter) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter,
                        color = if (active) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// 12. Saved photoshoots gallery portfolio deck (Tab 5)
@Composable
fun PortfolioGalleryDeck(viewModel: GlamourViewModel) {
    val photos by viewModel.portfolioPhotos.collectAsState()
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "STUDIO MODEL PORTFOLIO",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${photos.size} saved editorial poses & designs",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
        
        if (photos.isNotEmpty()) {
            TextButton(
                onClick = {
                    viewModel.clearPortfolio()
                    Toast.makeText(context, "Cleared portfolio!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red.copy(alpha = 0.8f))
            ) {
                Text("Clear All", fontSize = 11.sp)
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (photos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, Color.DarkGray.copy(alpha = 0.3f)), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = "No photos saved yet",
                    tint = Color.Gray,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No snapshots captured yet.",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Tap the camera top icon to save custom poses!",
                    color = Color.Gray,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(photos) { photo ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.DarkGray.copy(alpha = 0.4f)),
                    border = BorderStroke(0.5.dp, Color.DarkGray)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = photo.caption,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(photo.clothingColor)))
                                )
                            }
                            Text(
                                text = "${photo.clothingStyle} • ${photo.filter}",
                                color = Color.Gray,
                                fontSize = 8.sp,
                                maxLines = 1
                            )
                            if (photo.score < 100) {
                                Text(
                                    text = "Catwalk Score: ${photo.score}",
                                    color = EDITORIAL_GOLD,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    viewModel.loadPoseFromPhoto(photo)
                                    Toast.makeText(context, "Pose restored to sandbox!", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Restore Pose", fontSize = 10.sp, color = EDITORIAL_GOLD)
                            }
                            
                            IconButton(
                                onClick = { viewModel.deletePhoto(photo.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete snapshot",
                                    tint = Color.Red.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 13. Color interpolation helper
fun lerpColor(c1: Color, c2: Color, bias: Float): Color {
    val b = bias.coerceIn(0f, 1f)
    return Color(
        red = c1.red + (c2.red - c1.red) * b,
        green = c1.green + (c2.green - c1.green) * b,
        blue = c1.blue + (c2.blue - c1.blue) * b,
        alpha = c1.alpha + (c2.alpha - c1.alpha) * b
    )
}
