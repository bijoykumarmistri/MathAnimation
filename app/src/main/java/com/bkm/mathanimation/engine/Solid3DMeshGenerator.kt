package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.Solid3DType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Vec3(val x: Float, val y: Float, val z: Float)

data class Mesh3D(
    val vertices: List<Vec3>,
    val faces: List<IntArray>
)

object Solid3DMeshGenerator {

    private data class MeshKey(
        val type: Solid3DType,
        val radius: Float,
        val height: Float,
        val secondaryParam: Float,
        val segments: Int
    )

    private const val MAX_CACHE_SIZE = 24
    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<MeshKey, Mesh3D>(MAX_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<MeshKey, Mesh3D>?): Boolean {
            return size > MAX_CACHE_SIZE
        }
    }

    fun getMesh(
        type: Solid3DType,
        radius: Float,
        height: Float,
        secondaryParam: Float,
        segments: Int
    ): Mesh3D {
        val r = radius.coerceIn(0.2f, 6.0f)
        val h = height.coerceIn(0.2f, 8.0f)
        val sec = secondaryParam.coerceIn(0.1f, 2.0f)
        val seg = segments.coerceIn(3, 32)
        val key = MeshKey(type, r, h, sec, seg)

        synchronized(cacheLock) {
            cache[key]?.let { return it }
        }

        val mesh = when (type) {
            Solid3DType.CUBE -> buildCube(r, h, sec)
            Solid3DType.SPHERE -> buildSphere(r, seg)
            Solid3DType.DIAMOND -> buildDiamond(r, h, sec, seg)
            Solid3DType.PYRAMID -> buildConeOrPyramid(r, h, seg.coerceIn(3, 12))
            Solid3DType.CONE -> buildConeOrPyramid(r, h, seg.coerceIn(10, 32))
            Solid3DType.CYLINDER -> buildCylinderOrPrism(r, h, seg.coerceIn(12, 32))
            Solid3DType.PRISM -> buildCylinderOrPrism(r, h, seg.coerceIn(3, 12))
            Solid3DType.TORUS -> buildTorus(r, sec, seg)
        }
        synchronized(cacheLock) {
            cache[key] = mesh
        }
        return mesh
    }

    private fun buildCube(radius: Float, height: Float, secondaryParam: Float): Mesh3D {
        val hx = radius
        val hy = radius * (secondaryParam * 2f).coerceIn(0.2f, 3.0f)
        val hz = height * 0.5f

        val v = listOf(
            Vec3(-hx, -hy, -hz), // 0
            Vec3(hx, -hy, -hz),  // 1
            Vec3(hx, hy, -hz),   // 2
            Vec3(-hx, hy, -hz),  // 3
            Vec3(-hx, -hy, hz),  // 4
            Vec3(hx, -hy, hz),   // 5
            Vec3(hx, hy, hz),    // 6
            Vec3(-hx, hy, hz)    // 7
        )
        val f = listOf(
            intArrayOf(0, 3, 2, 1), // Bottom
            intArrayOf(4, 5, 6, 7), // Top
            intArrayOf(0, 1, 5, 4), // Front
            intArrayOf(2, 3, 7, 6), // Back
            intArrayOf(0, 4, 7, 3), // Left
            intArrayOf(1, 2, 6, 5)  // Right
        )
        return Mesh3D(v, f)
    }

    private fun buildSphere(radius: Float, segments: Int): Mesh3D {
        val latSteps = (segments / 2).coerceIn(6, 18)
        val lonSteps = segments.coerceIn(8, 28)

        val verts = ArrayList<Vec3>()
        val faces = ArrayList<IntArray>()

        // Index 0: North pole
        verts.add(Vec3(0f, 0f, radius))

        // Intermediate latitude rings (1 .. latSteps - 1)
        for (lat in 1 until latSteps) {
            val phi = PI * lat / latSteps // 0..PI from +Z to -Z
            val sinPhi = sin(phi).toFloat()
            val cosPhi = cos(phi).toFloat()
            for (lon in 0 until lonSteps) {
                val theta = 2.0 * PI * lon / lonSteps
                verts.add(
                    Vec3(
                        radius * sinPhi * cos(theta).toFloat(),
                        radius * sinPhi * sin(theta).toFloat(),
                        radius * cosPhi
                    )
                )
            }
        }

        // South pole
        val southIdx = verts.size
        verts.add(Vec3(0f, 0f, -radius))

        // Top cap triangles
        for (lon in 0 until lonSteps) {
            val next = (lon + 1) % lonSteps
            faces.add(intArrayOf(0, 1 + lon, 1 + next))
        }

        // Middle quad strips
        for (lat in 0 until latSteps - 2) {
            val rowA = 1 + lat * lonSteps
            val rowB = 1 + (lat + 1) * lonSteps
            for (lon in 0 until lonSteps) {
                val next = (lon + 1) % lonSteps
                faces.add(intArrayOf(rowA + lon, rowB + lon, rowB + next, rowA + next))
            }
        }

        // Bottom cap triangles
        val lastRow = 1 + (latSteps - 2) * lonSteps
        for (lon in 0 until lonSteps) {
            val next = (lon + 1) % lonSteps
            faces.add(intArrayOf(lastRow + lon, southIdx, lastRow + next))
        }

        return Mesh3D(verts, faces)
    }

    private fun buildDiamond(radius: Float, height: Float, crownRatio: Float, segments: Int): Mesh3D {
        val n = segments.coerceIn(6, 16)
        val crownH = crownRatio.coerceIn(0.2f, 0.5f)
        val zTable = height * 0.35f
        val zGirdle = zTable - height * (crownH * 0.52f)
        val zCulet = -height * 0.65f
        val rTable = radius * 0.58f

        val verts = ArrayList<Vec3>(2 * n + 2)
        val faces = ArrayList<IntArray>(3 * n + 1)

        // 0 .. n-1: Top flat table ring
        for (i in 0 until n) {
            val a = 2.0 * PI * i / n
            verts.add(Vec3(rTable * cos(a).toFloat(), rTable * sin(a).toFloat(), zTable))
        }
        // n .. 2n-1: Girdle ring rotated by PI/n for alternating gem facets
        val halfStep = PI / n
        for (i in 0 until n) {
            val a = 2.0 * PI * i / n + halfStep
            verts.add(Vec3(radius * cos(a).toFloat(), radius * sin(a).toFloat(), zGirdle))
        }
        // 2n: Bottom culet tip
        val culetIdx = verts.size
        verts.add(Vec3(0f, 0f, zCulet))

        // Flat top table polygon
        faces.add(IntArray(n) { it })

        // Crown & Pavilion facets
        for (i in 0 until n) {
            val next = (i + 1) % n
            val gCurr = n + i
            val gNext = n + next
            faces.add(intArrayOf(i, next, gCurr))
            faces.add(intArrayOf(next, gNext, gCurr))
            faces.add(intArrayOf(gCurr, gNext, culetIdx))
        }

        return Mesh3D(verts, faces)
    }

    private fun buildConeOrPyramid(radius: Float, height: Float, n: Int): Mesh3D {
        val halfH = height * 0.5f
        val verts = ArrayList<Vec3>(n + 1)
        val faces = ArrayList<IntArray>(n + 1)

        for (i in 0 until n) {
            val a = 2.0 * PI * i / n
            verts.add(Vec3(radius * cos(a).toFloat(), radius * sin(a).toFloat(), -halfH))
        }
        val apexIdx = n
        verts.add(Vec3(0f, 0f, halfH))

        for (i in 0 until n) {
            val next = (i + 1) % n
            faces.add(intArrayOf(i, next, apexIdx))
        }
        faces.add(IntArray(n) { n - 1 - it })

        return Mesh3D(verts, faces)
    }

    private fun buildCylinderOrPrism(radius: Float, height: Float, n: Int): Mesh3D {
        val halfH = height * 0.5f
        val verts = ArrayList<Vec3>(2 * n)
        val faces = ArrayList<IntArray>(n + 2)

        for (i in 0 until n) {
            val a = 2.0 * PI * i / n
            verts.add(Vec3(radius * cos(a).toFloat(), radius * sin(a).toFloat(), -halfH))
        }
        for (i in 0 until n) {
            val a = 2.0 * PI * i / n
            verts.add(Vec3(radius * cos(a).toFloat(), radius * sin(a).toFloat(), halfH))
        }

        for (i in 0 until n) {
            val next = (i + 1) % n
            faces.add(intArrayOf(i, next, n + next, n + i))
        }
        faces.add(IntArray(n) { n + it })
        faces.add(IntArray(n) { n - 1 - it })

        return Mesh3D(verts, faces)
    }

    private fun buildTorus(majorRadius: Float, tubeRatio: Float, segments: Int): Mesh3D {
        val uSteps = segments.coerceIn(12, 28)
        val vSteps = (segments * 2 / 3).coerceIn(8, 18)
        val rTube = (majorRadius * tubeRatio).coerceIn(0.1f, majorRadius * 0.85f)

        val verts = ArrayList<Vec3>(uSteps * vSteps)
        val faces = ArrayList<IntArray>(uSteps * vSteps)

        for (u in 0 until uSteps) {
            val theta = 2.0 * PI * u / uSteps
            val cosT = cos(theta).toFloat()
            val sinT = sin(theta).toFloat()
            for (v in 0 until vSteps) {
                val phi = 2.0 * PI * v / vSteps
                val cosP = cos(phi).toFloat()
                val sinP = sin(phi).toFloat()
                val ringR = majorRadius + rTube * cosP
                verts.add(Vec3(ringR * cosT, ringR * sinT, rTube * sinP))
            }
        }

        for (u in 0 until uSteps) {
            val uNext = (u + 1) % uSteps
            for (v in 0 until vSteps) {
                val vNext = (v + 1) % vSteps
                val a = u * vSteps + v
                val b = uNext * vSteps + v
                val c = uNext * vSteps + vNext
                val d = u * vSteps + vNext
                faces.add(intArrayOf(a, b, c, d))
            }
        }

        return Mesh3D(verts, faces)
    }
}
