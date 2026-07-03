package com.example.physics

import android.util.Log
import kotlin.math.sin
import kotlin.math.sqrt

data class JointInfo(
    val id: Int,
    val name: String,
    val isInteractive: Boolean = true,
    val relativeSize: Float = 12f // Drag handle size
)

class PhysicsParticle(
    var x: Float,
    var y: Float,
    var px: Float = x,
    var py: Float = y,
    var isStatic: Boolean = false,
    var friction: Float = 0.98f
) {
    fun update(gravity: Float, windX: Float, windY: Float) {
        if (isStatic) return
        val vx = (x - px) * friction + windX
        val vy = (y - py) * friction + gravity
        px = x
        py = y
        x += vx
        y += vy
    }
}

class PhysicsLink(
    val p1: PhysicsParticle,
    val p2: PhysicsParticle,
    val length: Float,
    val isHidden: Boolean = false,
    val colorHex: String? = null
) {
    fun solve() {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 0.001f) {
            val diff = length - dist
            val percent = (diff / dist) * 0.5f
            val ox = dx * percent
            val oy = dy * percent

            if (!p1.isStatic) {
                p1.x -= ox
                p1.y -= oy
            }
            if (!p2.isStatic) {
                p2.x += ox
                p2.y += oy
            }
        }
    }
}

class ModelPhysicsSimulation {
    val particles = mutableMapOf<Int, PhysicsParticle>()
    val links = mutableListOf<PhysicsLink>()
    
    // Joint Index definitions
    companion object {
        const val HEAD = 0
        const val NECK = 1
        const val SHOULDER_L = 2
        const val SHOULDER_R = 3
        const val ELBOW_L = 4
        const val ELBOW_R = 5
        const val HAND_L = 6
        const val HAND_R = 7
        const val SPINE = 8
        const val HIPS = 9
        const val HIP_L = 10
        const val HIP_R = 11
        const val KNEE_L = 12
        const val KNEE_R = 13
        const val FOOT_L = 14
        const val FOOT_R = 15
        
        val JOINTS = listOf(
            JointInfo(HEAD, "Head", relativeSize = 20f),
            JointInfo(NECK, "Neck", isInteractive = false),
            JointInfo(SHOULDER_L, "L Shoulder"),
            JointInfo(SHOULDER_R, "R Shoulder"),
            JointInfo(ELBOW_L, "L Elbow"),
            JointInfo(ELBOW_R, "R Elbow"),
            JointInfo(HAND_L, "L Hand", relativeSize = 14f),
            JointInfo(HAND_R, "R Hand", relativeSize = 14f),
            JointInfo(SPINE, "Spine", isInteractive = false),
            JointInfo(HIPS, "Hips"),
            JointInfo(HIP_L, "L Hip", isInteractive = false),
            JointInfo(HIP_R, "R Hip", isInteractive = false),
            JointInfo(KNEE_L, "L Knee"),
            JointInfo(KNEE_R, "R Knee"),
            JointInfo(FOOT_L, "L Foot", relativeSize = 14f),
            JointInfo(FOOT_R, "R Foot", relativeSize = 14f)
        )
    }

    // Fabric strands for gown simulation (hanging from hips or waist)
    // List of hair particles
    val hairStrands = mutableListOf<List<PhysicsParticle>>()
    // List of gown / fabric chain strands
    val gownStrands = mutableListOf<List<PhysicsParticle>>()
    
    private var time = 0f
    
    init {
        resetToPosePreset(PosePreset.DEFAULT)
    }

    fun resetToPosePreset(preset: PosePreset) {
        particles.clear()
        links.clear()
        hairStrands.clear()
        gownStrands.clear()

        val cy = 400f
        val cx = 250f

        // Initialize skeleton particles
        particles[HEAD] = PhysicsParticle(cx, cy - 140f)
        particles[NECK] = PhysicsParticle(cx, cy - 100f)
        particles[SHOULDER_L] = PhysicsParticle(cx - 35f, cy - 80f)
        particles[SHOULDER_R] = PhysicsParticle(cx + 35f, cy - 80f)
        particles[ELBOW_L] = PhysicsParticle(cx - 55f, cy - 20f)
        particles[ELBOW_R] = PhysicsParticle(cx + 55f, cy - 20f)
        particles[HAND_L] = PhysicsParticle(cx - 65f, cy + 30f)
        particles[HAND_R] = PhysicsParticle(cx + 65f, cy + 30f)
        
        particles[SPINE] = PhysicsParticle(cx, cy - 10f)
        particles[HIPS] = PhysicsParticle(cx, cy + 60f, isStatic = true) // Anchor pelvis as static to center pose
        particles[HIP_L] = PhysicsParticle(cx - 20f, cy + 70f)
        particles[HIP_R] = PhysicsParticle(cx + 20f, cy + 70f)
        
        particles[KNEE_L] = PhysicsParticle(cx - 25f, cy + 140f)
        particles[KNEE_R] = PhysicsParticle(cx + 25f, cy + 140f)
        particles[FOOT_L] = PhysicsParticle(cx - 25f, cy + 220f)
        particles[FOOT_R] = PhysicsParticle(cx + 25f, cy + 220f)

        // Set up the bone constraint links
        addBoneLink(HEAD, NECK, 40f)
        addBoneLink(NECK, SPINE, 90f)
        addBoneLink(SPINE, HIPS, 70f)
        
        addBoneLink(NECK, SHOULDER_L, 40f)
        addBoneLink(NECK, SHOULDER_R, 40f)
        addBoneLink(SHOULDER_L, ELBOW_L, 65f)
        addBoneLink(SHOULDER_R, ELBOW_R, 65f)
        addBoneLink(ELBOW_L, HAND_L, 60f)
        addBoneLink(ELBOW_R, HAND_R, 60f)
        
        addBoneLink(HIPS, HIP_L, 20f)
        addBoneLink(HIPS, HIP_R, 20f)
        addBoneLink(HIP_L, KNEE_L, 75f)
        addBoneLink(HIP_R, KNEE_R, 75f)
        addBoneLink(KNEE_L, FOOT_L, 80f)
        addBoneLink(KNEE_R, FOOT_R, 80f)
        
        // Structure stabilization links
        addBoneLink(SHOULDER_L, SHOULDER_R, 70f)
        addBoneLink(HIP_L, HIP_R, 40f)

        // Create elegant flowing long hair strands (connected to HEAD)
        val headParticle = particles[HEAD]!!
        val hairCount = 4
        val hairSegmentLength = 18f
        for (h in 0 until hairCount) {
            val strand = mutableListOf<PhysicsParticle>()
            // Shift offset slightly around head
            val ox = -15f + h * 10f
            var lastPart = PhysicsParticle(headParticle.x + ox, headParticle.y + 10f)
            strand.add(lastPart)
            
            for (seg in 0..4) {
                val nextPart = PhysicsParticle(lastPart.x + (ox * 0.1f), lastPart.y + hairSegmentLength)
                strand.add(nextPart)
                lastPart = nextPart
            }
            hairStrands.add(strand)
        }

        // Create couture flowing gown fabric strands (hanging from HIPS and spine)
        val hipsParticle = particles[HIPS]!!
        val gownCount = 7
        val gownSegmentLength = 22f
        for (g in 0 until gownCount) {
            val strand = mutableListOf<PhysicsParticle>()
            val gx = -35f + g * 11.5f
            var lastPart = PhysicsParticle(hipsParticle.x + gx, hipsParticle.y + 10f)
            strand.add(lastPart)
            
            for (seg in 0..6) {
                val nextPart = PhysicsParticle(lastPart.x + (gx * 0.15f), lastPart.y + gownSegmentLength)
                strand.add(nextPart)
                lastPart = nextPart
            }
            gownStrands.add(strand)
        }

        // Apply Preset offset adjustments
        applyPosePresetOffset(preset, cx, cy)
    }

    private fun addBoneLink(idx1: Int, idx2: Int, len: Float) {
        val p1 = particles[idx1] ?: return
        val p2 = particles[idx2] ?: return
        links.add(PhysicsLink(p1, p2, len))
    }

    private fun applyPosePresetOffset(preset: PosePreset, cx: Float, cy: Float) {
        val h = particles[HEAD]!!
        val n = particles[NECK]!!
        val sl = particles[SHOULDER_L]!!
        val sr = particles[SHOULDER_R]!!
        val el = particles[ELBOW_L]!!
        val er = particles[ELBOW_R]!!
        val hl = particles[HAND_L]!!
        val hr = particles[HAND_R]!!
        val s = particles[SPINE]!!
        val hp = particles[HIPS]!!
        val kl = particles[KNEE_L]!!
        val kr = particles[KNEE_R]!!
        val fl = particles[FOOT_L]!!
        val fr = particles[FOOT_R]!!

        when (preset) {
            PosePreset.DEFAULT -> {
                // Standing tall
            }
            PosePreset.CATWALK_STRUT -> {
                // Dynamic arm swinging, hips sway
                hp.x = cx - 15f
                s.x = cx - 5f
                n.x = cx
                h.x = cx + 2f
                
                // Left arm raised or on hip
                hl.x = cx - 45f
                hl.y = cy + 25f
                el.x = cx - 55f
                el.y = cy - 20f

                // Right arm swing back
                hr.x = cx + 50f
                hr.y = cy + 45f
                
                // Crossing legs
                kl.x = cx + 5f
                kr.x = cx - 10f
                fl.x = cx + 10f
                fr.x = cx - 12f
            }
            PosePreset.GLAMOUR_HAND_ON_HIP -> {
                // Left arm dramatically on hips, head tilted
                h.x = cx + 10f
                h.y = cy - 145f
                
                // Left Hand on hip (bend elbow out)
                hl.x = cx - 20f
                hl.y = cy + 50f
                el.x = cx - 65f
                el.y = cy + 5f

                // Right Hand raised touching head/hair
                hr.x = cx + 25f
                hr.y = cy - 110f
                er.x = cx + 65f
                er.y = cy - 70f
                
                // Elegant curve in hips/knees
                hp.x = cx + 15f
                kl.x = cx - 15f
                kr.x = cx + 20f
                fl.x = cx - 10f
                fr.x = cx + 15f
            }
            PosePreset.COUTURE_LEAN -> {
                // Body tilted diagonally in elegant fashion editorial lean
                hp.x = cx - 25f
                s.x = cx - 10f
                n.x = cx + 5f
                h.x = cx + 12f
                
                // Left arm straight down, right hand pointing away
                hl.x = cx - 50f
                hl.y = cy + 80f
                
                hr.x = cx + 75f
                hr.y = cy - 10f
                er.x = cx + 45f
                er.y = cy - 35f

                kl.x = cx - 35f
                kr.x = cx + 5f
                fl.x = cx - 30f
                fr.x = cx + 10f
            }
            PosePreset.SITTING_VIP -> {
                // Elevated sit pose (pelvis down, legs bent forward/folded)
                hp.y = cy + 110f
                s.y = cy + 40f
                n.y = cy - 25f
                h.y = cy - 65f

                // Knees bent high
                kl.x = cx - 50f
                kl.y = cy + 120f
                kr.x = cx + 10f
                kr.y = cy + 115f

                // Feet resting lower
                fl.x = cx - 60f
                fl.y = cy + 220f
                fr.x = cx + 30f
                fr.y = cy + 215f

                // Left hand resting on knee
                hl.x = cx - 50f
                hl.y = cy + 110f
                // Right hand touching chair/floor
                hr.x = cx + 60f
                hr.y = cy + 140f
            }
        }
        
        // Sync previous coordinates to avoid explosive jump on start
        for (p in particles.values) {
            p.px = p.x
            p.py = p.y
        }
    }

    fun stepSimulation(
        gravity: Float = 0.3f,
        windStrength: Float = 0f,
        windAngleRad: Float = 0f,
        iterations: Int = 8
    ) {
        time += 0.05f
        
        // Calculate wind components with elegant periodic wave
        val activeWindX = if (windStrength > 0) {
            val windBase = windStrength * sin(time * 2.5f)
            windBase * kotlin.math.cos(windAngleRad)
        } else {
            0f
        }
        val activeWindY = if (windStrength > 0) {
            windStrength * 0.1f * sin(time * 1.5f)
        } else {
            0f
        }

        // 1. Update Skeleton Particles
        for ((id, particle) in particles) {
            // Hips is generally our root anchor; we don't apply gravity/wind if it's kept static
            if (!particle.isStatic) {
                particle.update(gravity, activeWindX * 0.2f, activeWindY * 0.2f)
            }
        }

        // 2. Update Hair Particles (Chains)
        val headParticle = particles[HEAD]!!
        val neckParticle = particles[NECK]!!
        for (h in 0 until hairStrands.size) {
            val strand = hairStrands[h]
            // Pin the root hair particle relative to the head position
            val root = strand[0]
            val ox = -15f + h * 10f
            // Blend head-to-neck angle to follow head tilt
            val dx = headParticle.x - neckParticle.x
            val dy = headParticle.y - neckParticle.y
            val headLen = sqrt(dx*dx + dy*dy).coerceAtLeast(1f)
            val headDirX = dx / headLen
            val headDirY = dy / headLen
            
            // Perpendicular direction
            val perpX = -headDirY
            val perpY = headDirX
            
            root.x = headParticle.x + (perpX * ox * 0.8f) - (headDirX * 10f)
            root.y = headParticle.y + (perpY * ox * 0.8f) - (headDirY * 10f)
            root.isStatic = true

            // Simulate the rest of the chain
            for (i in 1 until strand.size) {
                val part = strand[i]
                part.update(gravity * 0.7f, activeWindX, activeWindY)
            }
        }

        // 3. Update Gown Fabric Particles (Chains)
        val hipsParticle = particles[HIPS]!!
        for (g in 0 until gownStrands.size) {
            val strand = gownStrands[g]
            val root = strand[0]
            val gx = -35f + g * 11.5f
            
            // Pin root of gown strand to hip contour
            root.x = hipsParticle.x + gx
            root.y = hipsParticle.y + 10f
            root.isStatic = true

            // Simulate remaining fabric links
            for (i in 1 until strand.size) {
                val part = strand[i]
                // Fabric has higher drag (lower friction multiplier) to look soft
                part.friction = 0.94f
                part.update(gravity * 0.8f, activeWindX * 1.5f, activeWindY)
                
                // CLOTH-BODY COLLISION: Prevent fabric from clipping into thigh/knee bones!
                // Push fabric outwards from knees or hips
                val kL = particles[KNEE_L]!!
                val kR = particles[KNEE_R]!!
                val fL = particles[FOOT_L]!!
                val fR = particles[FOOT_R]!!
                
                pushAway(part, kL, 25f)
                pushAway(part, kR, 25f)
                pushAway(part, fL, 20f)
                pushAway(part, fR, 20f)
            }
        }

        // 4. Resolve Constraints (Skeleton links and Chain lengths)
        for (iter in 0 until iterations) {
            // Resolve skeletal constraints
            for (link in links) {
                link.solve()
            }

            // Resolve hair link lengths (chain segment links)
            for (strand in hairStrands) {
                for (i in 0 until strand.size - 1) {
                    solveChainLink(strand[i], strand[i+1], 18f)
                }
            }

            // Resolve gown fabric link lengths
            for (strand in gownStrands) {
                for (i in 0 until strand.size - 1) {
                    solveChainLink(strand[i], strand[i+1], 22f)
                }
            }
        }
    }

    private fun pushAway(particle: PhysicsParticle, center: PhysicsParticle, radius: Float) {
        val dx = particle.x - center.x
        val dy = particle.y - center.y
        val dist = sqrt(dx*dx + dy*dy)
        if (dist < radius && dist > 0.01f) {
            val push = radius - dist
            particle.x += (dx / dist) * push
            particle.y += (dy / dist) * push
        }
    }

    private fun solveChainLink(p1: PhysicsParticle, p2: PhysicsParticle, length: Float) {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val dist = sqrt(dx*dx + dy*dy)
        if (dist > 0.001f) {
            val diff = length - dist
            val percent = (diff / dist) * 0.5f
            val ox = dx * percent
            val oy = dy * percent
            
            if (!p1.isStatic) {
                p1.x -= ox
                p1.y -= oy
            }
            if (!p2.isStatic) {
                p2.x += ox
                p2.y += oy
            }
        }
    }

    fun dragJoint(jointId: Int, touchX: Float, touchY: Float) {
        val p = particles[jointId] ?: return
        p.isStatic = true
        p.x = touchX
        p.y = touchY
        p.px = touchX
        p.py = touchY
    }

    fun releaseJoint(jointId: Int) {
        val p = particles[jointId] ?: return
        // Hips stays locked by default to keep model floating/anchored, unless user wants a pure free-fall ragdoll
        if (jointId != HIPS) {
            p.isStatic = false
        }
    }
}

enum class PosePreset {
    DEFAULT,
    CATWALK_STRUT,
    GLAMOUR_HAND_ON_HIP,
    COUTURE_LEAN,
    SITTING_VIP
}
