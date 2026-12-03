package com.example.physics

import com.example.domain.model.CancelCorner
import com.example.domain.model.DieType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class DiceBody(
    val id: Long,
    val dieType: DieType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var z: Float = 0f,
    var vz: Float = 0f,
    var angleDeg: Float = 0f,
    var omegaDeg: Float = 0f,
    var radius: Float = 84f,
    var massMultiplier: Float = 1.0f,
    var currentValue: Int = 1,
    var targetValue: Int = 1,
    var isRolling: Boolean = false,
    var isCooked: Boolean = false,
    var cookHeat: Float = 0f,
    var jitterX: Float = 0f,
    var jitterY: Float = 0f,
    var savedX: Float = x,
    var savedY: Float = y,
    var savedAngleDeg: Float = angleDeg,
    var savedValue: Int = currentValue,
    var settleTimer: Float = 0f
)

interface PhysicsEventListener {
    fun onDieCollision(impactSpeed: Float, avgMass: Float)
    fun onTableBounce(impactSpeed: Float, mass: Float)
    fun onWallBounce(impactSpeed: Float, mass: Float)
    fun onAllDiceSettled(bodies: List<DiceBody>, wasCooked: Boolean)
}

class DicePhysicsWorld {
    val bodies = mutableListOf<DiceBody>()

    private var nextId = 1L
    private var arenaWidth = 0f
    private var arenaHeight = 0f

    var isDragging: Boolean = false
        private set
    private var grabbedIndex: Int = -1
    private var pointerX: Float = 0f
    private var pointerY: Float = 0f
    private var dragOffsets = mutableListOf<Pair<Float, Float>>()
    private var activeRollCooked: Boolean = false
    private var lastShakeTimeMs: Long = 0L
    private var dragVx: Float = 0f
    private var dragVy: Float = 0f
    private var lastDragUpdateNanos: Long = 0L
    private var activeOutcomesSampler: (DieType) -> Int = { Random.nextInt(1, it.sides + 1) }

    fun updateArenaSize(width: Float, height: Float, dieRadiusPx: Float) {
        if (width <= 0f || height <= 0f) return
        val firstInit = arenaWidth <= 0f || arenaHeight <= 0f
        arenaWidth = width
        arenaHeight = height

        bodies.forEach { it.radius = dieRadiusPx }
        if (firstInit && bodies.isEmpty()) {
            resetToSingleDie(DieType.D20, 1.0f, 20)
        } else {
            clampBodiesInsideArena()
        }
    }

    fun resetToSingleDie(type: DieType, mass: Float, initialValue: Int) {
        bodies.clear()
        val cx = if (arenaWidth > 0f) arenaWidth * 0.5f else 300f
        val cy = if (arenaHeight > 0f) arenaHeight * 0.48f else 400f
        val r = computeRadius()
        bodies.add(
            DiceBody(
                id = nextId++,
                dieType = type,
                x = cx,
                y = cy,
                radius = r,
                massMultiplier = mass,
                currentValue = initialValue,
                targetValue = initialValue
            )
        )
    }

    fun setDiceMasses(massLookup: (DieType) -> Float) {
        bodies.forEach { it.massMultiplier = massLookup(it.dieType) }
    }

    fun addDie(type: DieType, mass: Float, initialValue: Int, maxCount: Int = 8): Boolean {
        if (bodies.size >= maxCount) return false
        val r = computeRadius()
        val cx = (if (arenaWidth > 0f) arenaWidth * 0.5f else 300f) +
            (Random.nextFloat() - 0.5f) * r * 2.2f
        val cy = (if (arenaHeight > 0f) arenaHeight * 0.48f else 400f) +
            (Random.nextFloat() - 0.5f) * r * 2.2f
        bodies.add(
            DiceBody(
                id = nextId++,
                dieType = type,
                x = cx.coerceIn(r + 8f, (arenaWidth - r - 8f).coerceAtLeast(r + 8f)),
                y = cy.coerceIn(r + 8f, (arenaHeight - r - 8f).coerceAtLeast(r + 8f)),
                radius = r,
                massMultiplier = mass,
                currentValue = initialValue,
                targetValue = initialValue
            )
        )
        return true
    }

    fun removeDie(id: Long) {
        if (bodies.size <= 1) return
        bodies.removeAll { it.id == id }
    }

    fun launchAutoRoll(
        outcomesSampler: (DieType) -> Int,
        massLookup: (DieType) -> Float,
        physicsEnabled: Boolean
    ) {
        if (bodies.isEmpty()) return
        activeRollCooked = false
        activeOutcomesSampler = outcomesSampler
        val cx = if (arenaWidth > 0f) arenaWidth * 0.5f else 300f
        val cy = if (arenaHeight > 0f) arenaHeight * 0.5f else 400f

        bodies.forEachIndexed { idx, body ->
            val mass = massLookup(body.dieType)
            body.massMultiplier = mass
            body.currentValue = outcomesSampler(body.dieType)
            body.targetValue = body.currentValue
            body.isCooked = false
            body.cookHeat = 0f
            body.jitterX = 0f
            body.jitterY = 0f
            body.isRolling = true
            body.settleTimer = 0f

            if (physicsEnabled) {
                val angle = (idx.toFloat() / bodies.size.coerceAtLeast(1)) * 2f * PI.toFloat() +
                    Random.nextFloat() * 0.9f
                val speed = (850f + Random.nextFloat() * 650f) / sqrt(mass.coerceIn(0.5f, 2.0f))
                val dx = cx - body.x
                val dy = cy - body.y
                body.vx = cos(angle) * speed + dx * 1.4f
                body.vy = sin(angle) * speed + dy * 1.4f
                body.z = 26f + Random.nextFloat() * 24f
                body.vz = (520f + Random.nextFloat() * 280f) / sqrt(mass.coerceIn(0.6f, 1.8f))
                body.omegaDeg = (Random.nextFloat() * 2f - 1f) * 980f
            } else {
                body.vx = 0f
                body.vy = 0f
                body.z = 0f
                body.vz = 0f
                body.omegaDeg = 360f
            }
        }
    }

    fun beginDrag(startX: Float, startY: Float): Boolean {
        if (bodies.isEmpty()) return false
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        bodies.forEachIndexed { idx, b ->
            val d = hypot(b.x - startX, b.y - startY)
            if (d < b.radius * 1.65f && d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        if (bestIdx == -1) return false

        isDragging = true
        grabbedIndex = bestIdx
        pointerX = startX
        pointerY = startY
        dragVx = 0f
        dragVy = 0f
        lastDragUpdateNanos = System.nanoTime()
        activeRollCooked = false
        dragOffsets.clear()

        val count = bodies.size
        bodies.forEachIndexed { idx, b ->
            b.savedX = b.x
            b.savedY = b.y
            b.savedAngleDeg = b.angleDeg
            b.savedValue = b.currentValue
            b.isRolling = false
            b.vx = 0f
            b.vy = 0f
            b.vz = 0f
            b.z = 16f
            b.isCooked = false
            b.cookHeat = 0f
            b.jitterX = 0f
            b.jitterY = 0f

            if (idx == bestIdx) {
                dragOffsets.add(0f to 0f)
            } else {
                val orbitIndex = if (idx < bestIdx) idx else idx - 1
                val ringSlots = (count - 1).coerceAtLeast(1)
                val theta = (orbitIndex.toFloat() / ringSlots) * 2f * PI.toFloat()
                val ringDist = b.radius * 1.55f
                dragOffsets.add(cos(theta) * ringDist to sin(theta) * ringDist)
            }
        }
        return true
    }

    fun updateDrag(x: Float, y: Float) {
        if (!isDragging) return
        val now = System.nanoTime()
        val dt = ((now - lastDragUpdateNanos) / 1_000_000_000f).coerceIn(0.004f, 0.08f)
        lastDragUpdateNanos = now
        val instVx = (x - pointerX) / dt
        val instVy = (y - pointerY) / dt
        // Exponential moving average tracks genuine drag speed smoothly
        dragVx = dragVx * 0.45f + instVx * 0.55f
        dragVy = dragVy * 0.45f + instVy * 0.55f
        pointerX = x
        pointerY = y
    }

    fun triggerHoldShake(intensity: Float, isPhoneShake: Boolean) {
        if (!isDragging) return
        val now = System.currentTimeMillis()
        lastShakeTimeMs = now
        if (isPhoneShake) {
            activeRollCooked = true
        }
        bodies.forEach { b ->
            if (isPhoneShake) {
                b.isCooked = true
                b.cookHeat = (b.cookHeat + 0.35f).coerceAtMost(1f)
            }
            val amp = (intensity * 10f).coerceIn(6f, 22f)
            b.jitterX = (Random.nextFloat() * 2f - 1f) * amp
            b.jitterY = (Random.nextFloat() * 2f - 1f) * amp
            b.angleDeg += (Random.nextFloat() * 2f - 1f) * 28f
            b.currentValue = activeOutcomesSampler(b.dieType)
        }
    }

    fun isPointerInCancelCornerRoot(
        corner: CancelCorner,
        rootX: Float,
        rootY: Float,
        rootWidth: Float,
        rootHeight: Float,
        zoneSizePx: Float
    ): Boolean {
        if (rootWidth <= 0f || rootHeight <= 0f) return false
        return when (corner) {
            CancelCorner.TOP_LEFT -> rootX <= zoneSizePx && rootY <= zoneSizePx
            CancelCorner.TOP_RIGHT -> rootX >= rootWidth - zoneSizePx && rootY <= zoneSizePx
            CancelCorner.BOTTOM_LEFT -> rootX <= zoneSizePx && rootY >= rootHeight - zoneSizePx
            CancelCorner.BOTTOM_RIGHT -> rootX >= rootWidth - zoneSizePx && rootY >= rootHeight - zoneSizePx
        }
    }

    fun cancelDragRestore() {
        isDragging = false
        grabbedIndex = -1
        dragVx = 0f
        dragVy = 0f
        activeRollCooked = false
        bodies.forEach { b ->
            b.x = b.savedX
            b.y = b.savedY
            b.angleDeg = b.savedAngleDeg
            b.currentValue = b.savedValue
            b.targetValue = b.savedValue
            b.vx = 0f
            b.vy = 0f
            b.z = 0f
            b.vz = 0f
            b.omegaDeg = 0f
            b.isRolling = false
            b.isCooked = false
            b.cookHeat = 0f
            b.jitterX = 0f
            b.jitterY = 0f
        }
    }

    fun releaseDragAndRoll(
        releaseVx: Float,
        releaseVy: Float,
        outcomesSampler: (DieType) -> Int,
        massLookup: (DieType) -> Float,
        physicsEnabled: Boolean
    ) {
        if (!isDragging) return
        isDragging = false
        grabbedIndex = -1
        activeOutcomesSampler = outcomesSampler

        // Blend VelocityTracker with instantaneous EMA drag velocity so fast flicks aren't damped by finger lift
        val trackerSpeed = hypot(releaseVx, releaseVy)
        val emaSpeed = hypot(dragVx, dragVy)
        val rawVx = if (trackerSpeed >= emaSpeed * 0.7f) releaseVx else (releaseVx * 0.45f + dragVx * 0.55f)
        val rawVy = if (trackerSpeed >= emaSpeed * 0.7f) releaseVy else (releaseVy * 0.45f + dragVy * 0.55f)
        dragVx = 0f
        dragVy = 0f

        val clampedVx = rawVx.coerceIn(-4200f, 4200f)
        val clampedVy = rawVy.coerceIn(-4200f, 4200f)
        val releaseSpeed = hypot(clampedVx, clampedVy)
        val cookedBoost = if (activeRollCooked) 1.58f else 1.0f

        bodies.forEachIndexed { idx, b ->
            val mass = massLookup(b.dieType)
            b.massMultiplier = mass
            b.currentValue = outcomesSampler(b.dieType)
            b.targetValue = b.currentValue
            b.isCooked = activeRollCooked
            b.jitterX = 0f
            b.jitterY = 0f
            b.isRolling = true
            b.settleTimer = 0f

            if (physicsEnabled) {
                val scatterAngle = (idx * 2.1f) + Random.nextFloat() * 0.9f
                // Cluster spread scales proportionally with drag velocity (soft drop stays calm, hard fling scatters)
                val multiDieSpread = if (bodies.size > 1) 45f + releaseSpeed * 0.14f else 0f
                val cookedMinimum = if (activeRollCooked && releaseSpeed < 300f) 520f else 0f
                val spreadMag = (multiDieSpread + cookedMinimum) * cookedBoost
                val invSqrtMass = 1f / sqrt(mass.coerceIn(0.5f, 2.0f))

                b.vx = (clampedVx * cookedBoost + cos(scatterAngle) * spreadMag) * invSqrtMass
                b.vy = (clampedVy * cookedBoost + sin(scatterAngle) * spreadMag) * invSqrtMass

                // Bounce height and vertical impulse directly follow drag release speed
                val speedFactor = (releaseSpeed / 1800f).coerceIn(0.05f, 1.8f)
                b.z = (14f + speedFactor * 34f) * (if (activeRollCooked) 1.25f else 1.0f)
                b.vz = (95f + releaseSpeed * 0.36f).coerceIn(95f, 1080f) *
                    (if (activeRollCooked) 1.35f else 1.0f) * invSqrtMass

                // Spin speed proportional to release velocity + slight random direction torque
                val spinDirection = if ((clampedVx + clampedVy) >= 0f) 1f else -1f
                val baseSpin = (70f + releaseSpeed * 0.65f).coerceIn(70f, 1950f)
                b.omegaDeg = spinDirection * baseSpin * (0.75f + Random.nextFloat() * 0.5f) *
                    (if (activeRollCooked) 1.35f else 1.0f) * invSqrtMass
            } else {
                b.vx = 0f
                b.vy = 0f
                b.z = 0f
                b.vz = 0f
                b.omegaDeg = 320f
            }
        }
    }

    fun step(dt: Float, physicsEnabled: Boolean, listener: PhysicsEventListener) {
        if (arenaWidth <= 0f || arenaHeight <= 0f || bodies.isEmpty()) return

        if (isDragging) {
            val now = System.currentTimeMillis()
            val decayJitter = now - lastShakeTimeMs > 110L
            // Decay drag velocity if pointer stays stationary while held
            val dragDecay = kotlin.math.exp(-9f * dt)
            dragVx *= dragDecay
            dragVy *= dragDecay
            val dragSpeed = hypot(dragVx, dragVy)
            val speedNorm = (dragSpeed / 1600f).coerceIn(0f, 1.5f)

            bodies.forEachIndexed { idx, b ->
                val offset = dragOffsets.getOrNull(idx) ?: (0f to 0f)
                val targetX = (pointerX + offset.first).coerceIn(b.radius, arenaWidth - b.radius)
                val targetY = (pointerY + offset.second).coerceIn(b.radius, arenaHeight - b.radius)
                // Grabbed die tracks crisply; trailing cluster dice lag slightly heavier at high drag speed
                val followStiffness = if (idx == grabbedIndex) 26f else (18f / sqrt(b.massMultiplier))
                b.x += (targetX - b.x) * (dt * followStiffness).coerceAtMost(1f)
                b.y += (targetY - b.y) * (dt * followStiffness).coerceAtMost(1f)

                // Lift & tumble proportionally to drag speed
                val targetZ = 14f + speedNorm * 30f
                b.z += (targetZ - b.z) * (dt * 12f).coerceAtMost(1f)
                val spinDir = if (dragVx + dragVy >= 0f) 1f else -1f
                b.angleDeg += spinDir * (dragSpeed * 0.28f) * dt
                if (dragSpeed > 900f && Random.nextFloat() < (speedNorm * 0.14f)) {
                    b.currentValue = activeOutcomesSampler(b.dieType)
                }

                if (decayJitter) {
                    b.jitterX *= 0.72f
                    b.jitterY *= 0.72f
                }
                if (b.isCooked) {
                    b.cookHeat = (b.cookHeat * 0.996f).coerceAtLeast(0.7f)
                    b.angleDeg += 220f * dt
                }
            }
            return
        }

        var anyStillRolling = false

        for (b in bodies) {
            if (!b.isRolling) {
                if (b.cookHeat > 0f) {
                    b.cookHeat = (b.cookHeat - dt * 0.35f).coerceAtLeast(0f)
                }
                continue
            }
            anyStillRolling = true

            if (!physicsEnabled) {
                b.settleTimer += dt
                b.angleDeg += b.omegaDeg * dt
                if (b.settleTimer < 0.24f) {
                    if (Random.nextFloat() < 0.38f) {
                        b.currentValue = activeOutcomesSampler(b.dieType)
                    }
                } else {
                    // Final value locks to whatever face is reached when motion stops
                    b.targetValue = b.currentValue
                    b.omegaDeg = 0f
                    b.isRolling = false
                }
                continue
            }

            // Pseudo-3D vertical gravity & bounce
            val gravity = 2800f * b.massMultiplier.coerceIn(0.6f, 1.8f)
            b.vz -= gravity * dt
            b.z += b.vz * dt
            if (b.z <= 0f) {
                b.z = 0f
                val impact = abs(b.vz)
                if (impact > 95f) {
                    val baseRestitution = (0.56f / sqrt(b.massMultiplier.coerceIn(0.5f, 2.0f)))
                        .coerceIn(0.28f, 0.72f)
                    val restitution = if (b.isCooked) {
                        (baseRestitution * 1.24f).coerceAtMost(0.86f)
                    } else {
                        baseRestitution
                    }
                    b.vz = impact * restitution
                    listener.onTableBounce(impact, b.massMultiplier)
                    if (impact > 150f) {
                        b.currentValue = activeOutcomesSampler(b.dieType)
                    }
                } else {
                    b.vz = 0f
                }
            }

            // Linear movement & felt friction (cooked dice glide & ricochet longer)
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.angleDeg += b.omegaDeg * dt

            val onFelt = b.z <= 0.5f
            val baseDamping = if (onFelt) 3.35f * sqrt(b.massMultiplier) else 0.72f
            val dampingRate = if (b.isCooked && onFelt) baseDamping * 0.65f else baseDamping
            val factor = kotlin.math.exp(-dampingRate * dt)
            b.vx *= factor
            b.vy *= factor
            b.omegaDeg *= kotlin.math.exp(-(if (onFelt) 3.7f else 0.9f) * dt)

            // Face changes naturally while tumbling quickly; stabilizes smoothly before stopping
            val linearSpeed = hypot(b.vx, b.vy)
            if (linearSpeed > 110f && Random.nextFloat() < 0.24f) {
                b.currentValue = activeOutcomesSampler(b.dieType)
            }

            // Wall bounds collision — cooked dice ricochet harder off walls
            val minX = b.radius
            val maxX = (arenaWidth - b.radius).coerceAtLeast(minX)
            val minY = b.radius
            val maxY = (arenaHeight - b.radius).coerceAtLeast(minY)
            val wallRestitution = if (b.isCooked) 0.94f else 0.72f

            if (b.x < minX) {
                b.x = minX
                val spd = abs(b.vx)
                b.vx = spd * wallRestitution
                if (spd > 70f) {
                    listener.onWallBounce(spd, b.massMultiplier)
                    if (spd > 130f) b.currentValue = activeOutcomesSampler(b.dieType)
                }
            } else if (b.x > maxX) {
                b.x = maxX
                val spd = abs(b.vx)
                b.vx = -spd * wallRestitution
                if (spd > 70f) {
                    listener.onWallBounce(spd, b.massMultiplier)
                    if (spd > 130f) b.currentValue = activeOutcomesSampler(b.dieType)
                }
            }

            if (b.y < minY) {
                b.y = minY
                val spd = abs(b.vy)
                b.vy = spd * wallRestitution
                if (spd > 70f) {
                    listener.onWallBounce(spd, b.massMultiplier)
                    if (spd > 130f) b.currentValue = activeOutcomesSampler(b.dieType)
                }
            } else if (b.y > maxY) {
                b.y = maxY
                val spd = abs(b.vy)
                b.vy = -spd * wallRestitution
                if (spd > 70f) {
                    listener.onWallBounce(spd, b.massMultiplier)
                    if (spd > 130f) b.currentValue = activeOutcomesSampler(b.dieType)
                }
            }
        }

        // Die-to-die elastic collisions
        if (physicsEnabled && bodies.size > 1) {
            for (i in 0 until bodies.size) {
                for (j in i + 1 until bodies.size) {
                    val a = bodies[i]
                    val b = bodies[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist < minDist) {
                        val nx = if (dist > 0.001f) dx / dist else 1f
                        val ny = if (dist > 0.001f) dy / dist else 0f
                        val overlap = minDist - dist

                        val invMassA = 1f / a.massMultiplier.coerceIn(0.4f, 2.5f)
                        val invMassB = 1f / b.massMultiplier.coerceIn(0.4f, 2.5f)
                        val invSum = invMassA + invMassB

                        a.x -= nx * overlap * (invMassA / invSum)
                        a.y -= ny * overlap * (invMassA / invSum)
                        b.x += nx * overlap * (invMassB / invSum)
                        b.y += ny * overlap * (invMassB / invSum)

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny
                        if (velAlongNormal < 0f) {
                            val restitution = if (a.isCooked || b.isCooked) 0.95f else 0.78f
                            val jImpulse = -(1f + restitution) * velAlongNormal / invSum
                            val ix = jImpulse * nx
                            val iy = jImpulse * ny
                            a.vx -= ix * invMassA
                            a.vy -= iy * invMassA
                            b.vx += ix * invMassB
                            b.vy += iy * invMassB

                            val tang = rvx * (-ny) + rvy * nx
                            a.omegaDeg -= tang * 0.45f
                            b.omegaDeg += tang * 0.45f

                            if (abs(velAlongNormal) > 65f) {
                                listener.onDieCollision(
                                    abs(velAlongNormal),
                                    (a.massMultiplier + b.massMultiplier) * 0.5f
                                )
                                if (a.isRolling) a.currentValue = activeOutcomesSampler(a.dieType)
                                if (b.isRolling) b.currentValue = activeOutcomesSampler(b.dieType)
                            }
                        }
                    }
                }
            }
            clampBodiesInsideArena()
        }

        // Only settle once every die has completely stopped moving; lock targetValue to final face
        if (anyStillRolling) {
            var remainingRolling = 0
            for (b in bodies) {
                if (!b.isRolling) continue
                val speed = hypot(b.vx, b.vy)
                if (b.z <= 0.1f && abs(b.vz) < 12f && speed < 10f && abs(b.omegaDeg) < 12f) {
                    b.vx = 0f
                    b.vy = 0f
                    b.vz = 0f
                    b.z = 0f
                    b.omegaDeg = 0f
                    b.targetValue = b.currentValue
                    b.isRolling = false
                } else {
                    remainingRolling++
                }
            }
            if (remainingRolling == 0) {
                listener.onAllDiceSettled(bodies.toList(), activeRollCooked)
            }
        }
    }

    private fun clampBodiesInsideArena() {
        for (b in bodies) {
            val minX = b.radius
            val maxX = (arenaWidth - b.radius).coerceAtLeast(minX)
            val minY = b.radius
            val maxY = (arenaHeight - b.radius).coerceAtLeast(minY)
            b.x = b.x.coerceIn(minX, maxX)
            b.y = b.y.coerceIn(minY, maxY)
        }
    }

    private fun computeRadius(): Float {
        val minDim = kotlin.math.min(arenaWidth, arenaHeight)
        return (minDim * 0.115f).coerceIn(52f, 118f)
    }
}
