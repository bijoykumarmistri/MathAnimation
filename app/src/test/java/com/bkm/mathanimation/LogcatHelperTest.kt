package com.bkm.mathanimation

import com.bkm.mathanimation.data.LogLevelFilter
import com.bkm.mathanimation.data.LogcatHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogcatHelperTest {

    @Test
    fun testParseLineThreadtimeFormat() {
        val sampleLine = "02-23 15:30:45.123 12345 12345 E MathRenderer: Out of memory exception during 3D mesh creation"
        val parsed = LogcatHelper.parseLine(sampleLine)

        assertEquals('E', parsed.level)
        assertEquals("MathRenderer", parsed.tag)
        assertEquals("Out of memory exception during 3D mesh creation", parsed.message)
    }

    @Test
    fun testParseLineStandardFormat() {
        val sampleLine = "D/MathCanvas: Rendering 60 FPS frame"
        val parsed = LogcatHelper.parseLine(sampleLine)

        assertEquals('D', parsed.level)
        assertEquals("MathCanvas", parsed.tag)
        assertEquals("Rendering 60 FPS frame", parsed.message)
    }

    @Test
    fun testParseLineInferredError() {
        val sampleLine = "Uncaught NullPointerException in AnimationController"
        val parsed = LogcatHelper.parseLine(sampleLine)

        assertEquals('E', parsed.level)
        assertTrue(parsed.message.contains("NullPointerException"))
    }

    @Test
    fun testLogLevelFilterValues() {
        assertEquals("All", LogLevelFilter.ALL.label)
        assertEquals('E', LogLevelFilter.ERROR.tagChar)
        assertEquals('W', LogLevelFilter.WARN.tagChar)
        assertEquals('I', LogLevelFilter.INFO.tagChar)
        assertEquals('D', LogLevelFilter.DEBUG.tagChar)
        assertEquals('V', LogLevelFilter.VERBOSE.tagChar)
    }
}
