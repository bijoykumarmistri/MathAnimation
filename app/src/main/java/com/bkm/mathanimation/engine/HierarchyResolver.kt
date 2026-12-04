package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.applyEasing
import kotlin.math.cos
import kotlin.math.sin

data class ResolvedWorldTransform(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val rotationDeg: Float
) {
    fun toEvaluatedTransform(): EvaluatedTransform = EvaluatedTransform(
        x = x,
        y = y,
        scale = scale,
        rotationDeg = rotationDeg
    )
}

object HierarchyResolver {

    private const val MAX_DEPTH = 8
    private val fallbackExpressionCache = ExpressionCache()

    /**
     * Resolves a clip's final world transform by evaluating path-following (if set)
     * or composing its local evaluated transform with its ancestor chain (up to [MAX_DEPTH] levels),
     * strictly guarded against cycles.
     */
    fun resolveWorldTransform(
        clip: MathClip,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        t: Double = timeSec.toDouble(),
        params: Map<String, Double> = emptyMap(),
        expressionCache: ExpressionCache? = null
    ): ResolvedWorldTransform = resolveWorldTransformInternal(
        clip = clip,
        clipMap = clipMap,
        timeSec = timeSec,
        t = t,
        params = params,
        expressionCache = expressionCache,
        visited = emptySet(),
        depth = 0
    )

    internal fun resolveWorldTransformInternal(
        clip: MathClip,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        t: Double = timeSec.toDouble(),
        params: Map<String, Double> = emptyMap(),
        expressionCache: ExpressionCache? = null,
        visited: Set<String> = emptySet(),
        depth: Int = 0
    ): ResolvedWorldTransform {
        val selfLocal = KeyframeEvaluator.evaluateClipTransform(
            clip,
            (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        )
        if (depth >= MAX_DEPTH || clip.id in visited) {
            return ResolvedWorldTransform(
                x = selfLocal.x,
                y = selfLocal.y,
                z = clip.z,
                scale = selfLocal.scale,
                rotationDeg = selfLocal.rotationDeg
            )
        }
        val nextVisited = visited + clip.id

        // 1. Object-Follows-Path Mode
        if (clip.followPathClipId.isNotBlank()) {
            val pathClip = clipMap[clip.followPathClipId]
            if (pathClip != null && pathClip.id !in nextVisited) {
                val progress = resolvePathProgress(clip, timeSec, t, params, expressionCache)
                val sample = PathEvaluator.samplePathClip(
                    pathClip = pathClip,
                    progress = progress,
                    t = t,
                    params = params,
                    clipMap = clipMap,
                    timeSec = timeSec,
                    expressionCache = expressionCache ?: fallbackExpressionCache,
                    visitedIds = nextVisited
                )
                if (sample != null) {
                    return ResolvedWorldTransform(
                        x = sample.x + selfLocal.x,
                        y = sample.y + selfLocal.y,
                        z = sample.z + clip.z,
                        scale = selfLocal.scale,
                        rotationDeg = selfLocal.rotationDeg +
                            if (clip.alignToPathTangent) sample.tangentAngleDeg else 0f
                    )
                }
            }
        }

        // 2. Parent-Child Hierarchy Mode
        if (clip.parentClipId.isBlank()) {
            return ResolvedWorldTransform(
                x = selfLocal.x,
                y = selfLocal.y,
                z = clip.z,
                scale = selfLocal.scale,
                rotationDeg = selfLocal.rotationDeg
            )
        }

        val parentClip = clipMap[clip.parentClipId]
        if (parentClip == null || parentClip.id in nextVisited) {
            return ResolvedWorldTransform(
                x = selfLocal.x,
                y = selfLocal.y,
                z = clip.z,
                scale = selfLocal.scale,
                rotationDeg = selfLocal.rotationDeg
            )
        }

        val pWorld = resolveWorldTransformInternal(
            clip = parentClip,
            clipMap = clipMap,
            timeSec = timeSec,
            t = t,
            params = params,
            expressionCache = expressionCache,
            visited = nextVisited,
            depth = depth + 1
        )

        // Note: Canvas 2D and Projection3D treat +rotationDeg as clockwise on screen,
        // which corresponds to -rotationDeg radians in Y-up world coordinates.
        val rad = -Math.toRadians(pWorld.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        val scaledX = selfLocal.x * pWorld.scale
        val scaledY = selfLocal.y * pWorld.scale
        val rotatedX = scaledX * cosA - scaledY * sinA
        val rotatedY = scaledX * sinA + scaledY * cosA

        return ResolvedWorldTransform(
            x = pWorld.x + rotatedX,
            y = pWorld.y + rotatedY,
            z = pWorld.z + clip.z,
            scale = pWorld.scale * selfLocal.scale,
            rotationDeg = pWorld.rotationDeg + selfLocal.rotationDeg
        )
    }

    /**
     * Converts a desired world transform back into local transform coordinates relative
     * to [clip]'s followed path or parent (if any), so direct canvas manipulation works smoothly.
     */
    fun worldToLocalTransform(
        worldX: Float,
        worldY: Float,
        worldScale: Float,
        worldRotationDeg: Float,
        clip: MathClip,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        t: Double = timeSec.toDouble(),
        params: Map<String, Double> = emptyMap(),
        expressionCache: ExpressionCache? = null
    ): EvaluatedTransform {
        if (clip.followPathClipId.isNotBlank()) {
            val pathClip = clipMap[clip.followPathClipId]
            if (pathClip != null && !wouldCreateCycle(clip.id, pathClip.id, clipMap.values.toList())) {
                val progress = resolvePathProgress(clip, timeSec, t, params, expressionCache)
                val sample = PathEvaluator.samplePathClip(
                    pathClip = pathClip,
                    progress = progress,
                    t = t,
                    params = params,
                    clipMap = clipMap,
                    timeSec = timeSec,
                    expressionCache = expressionCache ?: fallbackExpressionCache,
                    visitedIds = setOf(clip.id)
                )
                if (sample != null) {
                    return EvaluatedTransform(
                        x = worldX - sample.x,
                        y = worldY - sample.y,
                        scale = worldScale,
                        rotationDeg = worldRotationDeg -
                            if (clip.alignToPathTangent) sample.tangentAngleDeg else 0f
                    )
                }
            }
        }

        val parentId = clip.parentClipId
        if (parentId.isBlank()) {
            return EvaluatedTransform(worldX, worldY, worldScale, worldRotationDeg)
        }
        val parent = clipMap[parentId]
            ?: return EvaluatedTransform(worldX, worldY, worldScale, worldRotationDeg)
        // Guard against hypothetical cycle if corrupted data exists
        if (wouldCreateCycle(clip.id, parentId, clipMap.values.toList())) {
            return EvaluatedTransform(worldX, worldY, worldScale, worldRotationDeg)
        }

        val pWorld = resolveWorldTransform(
            clip = parent,
            clipMap = clipMap,
            timeSec = timeSec,
            t = t,
            params = params,
            expressionCache = expressionCache
        )
        val safeScale = pWorld.scale.coerceAtLeast(1e-4f)
        val dx = (worldX - pWorld.x) / safeScale
        val dy = (worldY - pWorld.y) / safeScale

        val rad = -Math.toRadians(pWorld.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        val localX = dx * cosA + dy * sinA
        val localY = -dx * sinA + dy * cosA
        val localScale = (worldScale / safeScale).coerceIn(0.05f, 20f)
        val localRot = worldRotationDeg - pWorld.rotationDeg

        return EvaluatedTransform(localX, localY, localScale, localRot)
    }

    /**
     * Returns true if linking [childId] -> [candidateTargetId] (via parentClipId or followPathClipId)
     * would create a self-link or cycle across either dependency edge.
     */
    fun wouldCreateCycle(
        childId: String,
        candidateTargetId: String,
        clips: List<MathClip>
    ): Boolean {
        if (candidateTargetId.isBlank()) return false
        if (childId == candidateTargetId) return true

        val clipMap = clips.associateBy { it.id }
        val visited = HashSet<String>(8)
        val queue = ArrayDeque<String>(8)
        queue.addLast(candidateTargetId)

        while (queue.isNotEmpty()) {
            val cursorId = queue.removeFirst()
            if (cursorId == childId) return true
            if (!visited.add(cursorId)) continue
            val node = clipMap[cursorId] ?: continue
            if (node.parentClipId.isNotBlank()) queue.addLast(node.parentClipId)
            if (node.followPathClipId.isNotBlank()) queue.addLast(node.followPathClipId)
        }
        return false
    }

    internal fun resolvePathProgress(
        clip: MathClip,
        timeSec: Float,
        t: Double,
        params: Map<String, Double>,
        expressionCache: ExpressionCache?
    ): Float {
        if (clip.pathProgressExpr.isNotBlank()) {
            val cache = expressionCache ?: fallbackExpressionCache
            val evaluated = cache.evaluate(clip.pathProgressExpr, x = 0.0, t = t, params = params)
            if (evaluated != null && evaluated.isFinite()) {
                return evaluated.toFloat().coerceIn(0f, 1f)
            }
        }
        val rawP = ((timeSec - clip.startTimeSec) / clip.durationSec.coerceAtLeast(1e-4f))
            .coerceIn(0f, 1f)
        return applyEasing(rawP, clip.pathEasing).coerceIn(0f, 1f)
    }
}
