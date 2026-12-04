package com.bkm.mathanimation

import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.ConnectorStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HierarchyAndConnectorTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `SmartConnector and MathClip hierarchy fields round-trip cleanly`() {
        val project = MathProject(
            id = "hier-test",
            title = "Hierarchy Test",
            clips = listOf(
                MathClip(
                    id = "p1",
                    name = "Parent Shape",
                    x = 2f,
                    y = 1f,
                    isLocked = true,
                    isVisible = false,
                    zOrder = 3,
                    mathObject = MathObject.GeometricShape()
                ),
                MathClip(
                    id = "c1",
                    name = "Child Text",
                    parentClipId = "p1",
                    mathObject = MathObject.PlainText(text = "Attached")
                ),
                MathClip(
                    id = "conn1",
                    name = "Connector",
                    zOrder = 5,
                    mathObject = MathObject.SmartConnector(
                        fromClipId = "p1",
                        toClipId = "c1",
                        style = ConnectorStyle.SPRING,
                        coilCount = 10,
                        showLiveDistance = true,
                        labelText = "d = {{dist:2}}"
                    )
                )
            )
        )

        val encoded = json.encodeToString(project)
        val decoded = json.decodeFromString<MathProject>(encoded)
        assertEquals(3, decoded.clips.size)
        assertTrue(decoded.clips[0].isLocked)
        assertFalse(decoded.clips[0].isVisible)
        assertEquals(3, decoded.clips[0].zOrder)
        assertEquals("p1", decoded.clips[1].parentClipId)
        val conn = decoded.clips[2].mathObject as MathObject.SmartConnector
        assertEquals(ConnectorStyle.SPRING, conn.style)
        assertEquals(10, conn.coilCount)
        assertTrue(conn.showLiveDistance)
    }

    @Test
    fun `HierarchyResolver composes translation rotation scale and inverts back to local`() {
        val parent = MathClip(
            id = "parent",
            name = "Parent",
            x = 1f,
            y = 2f,
            z = 0.5f,
            scale = 2f,
            rotationDeg = 90f,
            mathObject = MathObject.GeometricShape()
        )
        val child = MathClip(
            id = "child",
            name = "Child",
            parentClipId = "parent",
            x = 1f,
            y = 0f,
            z = 0.25f,
            scale = 0.5f,
            rotationDeg = 15f,
            mathObject = MathObject.PlainText()
        )
        val clipMap = mapOf(parent.id to parent, child.id to child)
        val world = HierarchyResolver.resolveWorldTransform(child, clipMap, timeSec = 0.5f)

        // +90 deg clockwise on screen corresponds to -90 deg in Y-up world coordinates:
        // local (1, 0) * scale 2 -> (2, 0), rotated -90 deg -> (0, -2), plus parent (1, 2) -> (1, 0)
        assertEquals(1f, world.x, 1e-4f)
        assertEquals(0f, world.y, 1e-4f)
        assertEquals(0.75f, world.z, 1e-4f)
        assertEquals(1f, world.scale, 1e-4f)
        assertEquals(105f, world.rotationDeg, 1e-4f)

        val inverted = HierarchyResolver.worldToLocalTransform(
            worldX = world.x,
            worldY = world.y,
            worldScale = world.scale,
            worldRotationDeg = world.rotationDeg,
            clip = child,
            clipMap = clipMap,
            timeSec = 0.5f
        )
        assertEquals(1f, inverted.x, 1e-4f)
        assertEquals(0f, inverted.y, 1e-4f)
        assertEquals(0.5f, inverted.scale, 1e-4f)
        assertEquals(15f, inverted.rotationDeg, 1e-4f)
    }

    @Test
    fun `HierarchyResolver detects self and ancestor cycles`() {
        val a = MathClip(id = "A", name = "A", parentClipId = "B", mathObject = MathObject.PlainText())
        val b = MathClip(id = "B", name = "B", parentClipId = "C", mathObject = MathObject.PlainText())
        val c = MathClip(id = "C", name = "C", parentClipId = "", mathObject = MathObject.PlainText())
        val clips = listOf(a, b, c)

        assertTrue(HierarchyResolver.wouldCreateCycle("A", "A", clips))
        assertTrue(HierarchyResolver.wouldCreateCycle("C", "A", clips))
        assertTrue(HierarchyResolver.wouldCreateCycle("C", "B", clips))
        assertFalse(HierarchyResolver.wouldCreateCycle("A", "", clips))
        assertFalse(HierarchyResolver.wouldCreateCycle("B", "C", clips))
    }

    @Test
    fun `CanvasHitTester ignores locked and hidden clips, respects zOrder, and hits SmartConnector`() {
        val mapper = WorldCoordinateMapper(1920, 1080, CameraState(), is3DMode = false)
        val cache = LatexBitmapCache()

        val hiddenClip = MathClip(
            id = "hidden",
            name = "Hidden",
            x = 0f,
            y = 0f,
            isVisible = false,
            zOrder = 10,
            mathObject = MathObject.MathVector(startX = -1f, startY = 0f, endX = 1f, endY = 0f)
        )
        val lockedClip = MathClip(
            id = "locked",
            name = "Locked",
            x = 0f,
            y = 0f,
            isLocked = true,
            zOrder = 9,
            mathObject = MathObject.MathVector(startX = -1f, startY = 0f, endX = 1f, endY = 0f)
        )
        val backClip = MathClip(
            id = "back",
            name = "Back",
            x = 0f,
            y = 0f,
            zOrder = 1,
            mathObject = MathObject.MathVector(startX = -1f, startY = 0f, endX = 1f, endY = 0f)
        )
        val frontClip = MathClip(
            id = "front",
            name = "Front",
            x = 0f,
            y = 0f,
            zOrder = 5,
            mathObject = MathObject.MathVector(startX = -1f, startY = 0f, endX = 1f, endY = 0f)
        )

        val proj = MathProject(
            id = "hit",
            title = "Hit Test",
            clips = listOf(frontClip, backClip, lockedClip, hiddenClip)
        )
        val cx = mapper.worldToScreenX(0f)
        val cy = mapper.worldToScreenY(0f)
        assertEquals("front", CanvasHitTester.hitTest(cx, cy, proj, 0.5f, mapper, cache))

        // If front is locked, back should be hit
        val projLockedFront = proj.copy(
            clips = listOf(frontClip.copy(isLocked = true), backClip)
        )
        assertEquals("back", CanvasHitTester.hitTest(cx, cy, projLockedFront, 0.5f, mapper, cache))

        // Only locked/hidden clips -> null
        val projNoneHit = proj.copy(clips = listOf(hiddenClip, lockedClip))
        assertNull(CanvasHitTester.hitTest(cx, cy, projNoneHit, 0.5f, mapper, cache))

        // SmartConnector midpoint hit
        val connectorClip = MathClip(
            id = "conn",
            name = "Connector",
            mathObject = MathObject.SmartConnector(
                startX = -2f,
                startY = 1f,
                endX = 2f,
                endY = 1f
            )
        )
        val projConn = proj.copy(clips = listOf(connectorClip))
        val midX = mapper.worldToScreenX(0f)
        val midY = mapper.worldToScreenY(1f)
        assertEquals("conn", CanvasHitTester.hitTest(midX, midY, projConn, 0.5f, mapper, cache))
    }
}
