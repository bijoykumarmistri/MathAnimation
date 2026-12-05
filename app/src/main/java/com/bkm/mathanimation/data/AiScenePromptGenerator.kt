package com.bkm.mathanimation.data

object AiScenePromptGenerator {

    fun buildPrompt(userIdea: String = ""): String = buildString {
        appendLine("You are a 3Blue1Brown-style Math Animation Studio scene generator.")
        appendLine("RULES:")
        appendLine("1. Output ONLY a single valid JSON object. No prose, comments, or trailing commas.")
        appendLine("2. Escape ALL LaTeX backslashes in JSON strings as double backslashes (e.g. \\\\frac, \\\\theta, \\\\Delta).")
        appendLine("3. World coords at zoom 1.0: x in [-6.5, 6.5], y in [-3.6, 3.6]. fontSize is in 1080p px (44..84, default 64).")
        appendLine("4. Math expressions (graph, surface3d, parametric, ode, vectorfield, doubleslit) use exp4j syntax (+,-,*,/,^,sin,cos,tan,exp,sqrt,abs,pi,e; no ** or Math.).")
        appendLine()
        appendLine("TOP-LEVEL SCHEMA:")
        appendLine("""{ "title": "String", "durationSec": 8.0, "is3D": false, "camera": [...], "sliders": [...], "clips": [...] }""")
        appendLine("""- camera item: { "time": 0.0, "x": 0.0, "y": 0.0, "zoom": 1.0, "pitch": 55.0, "yaw": -45.0, "easing": "smooth" }""")
        appendLine("""- slider item: { "name": "a", "default": 1.0, "min": -5.0, "max": 5.0, "keys": [{ "time": 0.0, "value": 1.0, "easing": "smooth" }] }""")
        appendLine()
        appendLine("COMMON CLIP FIELDS:")
        appendLine("""id (short alias like "g1"), type, name, start, duration, track (optional 0..4), x, y, z, scale, rotation,""")
        appendLine("""color ("#58C4DD" or "blue"|"yellow"|"green"|"red"|"purple"|"teal"|"white"), entry ("draw"|"fade"|"pop"|"none"),""")
        appendLine("""entryDuration, exit ("fade"|"none"), easing ("smooth"|"linear"|"overshoot"), parentId, followPathId, alignToPath,""")
        appendLine("""keys: [{ "timeOffset": 0.0, "x": 0.0, "y": 0.0, "scale": 1.0, "rotation": 0.0, "easing": "smooth" }]""")
        appendLine()
        appendLine("SUPPORTED CLIP TYPES & KEY FIELDS:")
        appendLine("""- "grid": xMin, xMax, yMin, yMax, showLabels, matrixA, matrixB, matrixC, matrixD""")
        appendLine("""- "graph": expression (exp4j with x,t,sliders), xMin, xMax, strokeWidth""")
        appendLine("""- "latex": latex (supports {{slider:1}}), fontSize (default 64), stages: [{ "latex": "...", "timeOffset": 2.0 }]""")
        appendLine("""- "text": text (supports {{slider:1}}), fontSize (default 52), morphStages: [{ "text": "...", "timeOffset": 2.0 }]""")
        appendLine("""- "vector": startX, startY, endX, endY, endZ, label, endXExpr, endYExpr""")
        appendLine("""- "shape": shapeType ("CIRCLE"|"RECTANGLE"|"POLYGON"|"STAR"|"LINE"|"ARROW"), radius, width, height, sides, sidesExpr, fillAlpha, cutMode ("NONE"|"RADIAL_SLICES"|"VERTICAL_STRIPS"|"HORIZONTAL_STRIPS"|"ANGLE_SPLIT"), cutCount, sliceColors: ["#..."], morphStages: [{ "shapeType": "CIRCLE", "timeOffset": 2.0, "paramA": 1.5, "sides": 6 }]""")
        appendLine("""- "tangent": targetGraphClipId, xExpr, showSecant, dxExpr, showSlopeLabel""")
        appendLine("""- "integral": targetGraphClipId, xStartExpr, xEndExpr, numRectangles, method ("LEFT"|"RIGHT"|"MIDPOINT"|"EXACT"), fillAlpha""")
        appendLine("""- "surface3d": expression (x,y,t,sliders), xMin, xMax, yMin, yMax, resolution""")
        appendLine("""- "solid3d": solidType ("CUBE"|"SPHERE"|"DIAMOND"|"PYRAMID"|"CONE"|"CYLINDER"|"PRISM"|"TORUS"), radius, height, secondaryParam, segments, autoSpinSpeedDeg, fillAlpha, showWireframe""")
        appendLine("""- "parametric": xExpr, yExpr, zExpr (use u as curve param, t as time), tMin, tMax, showTracingDot""")
        appendLine("""- "numberline": minVal, maxVal, tickStep, unitFormat ("INTEGER"|"DECIMAL"|"PI_MULTIPLES"), pointers: [{ "valueExpr": "a", "label": "a" }], intervals: [{ "startExpr": "-2", "endExpr": "a", "includeStart": true, "includeEnd": false }]""")
        appendLine("""- "matrix": rows, cols, cells: ["=cos(t)",...], bracketStyle ("SQUARE"|"ROUND"|"DETERMINANT"|"TABLE"), revealMode ("ALL_AT_ONCE"|"ROW_BY_ROW"|"COL_BY_COL"|"CELL_BY_CELL"), highlightedRows: [0], highlightedCols: [], showHeaderRow, colorBasisColumns""")
        appendLine("""- "connector": fromClipId, toClipId, startX, startY, endX, endY, style ("ARROW"|"DOUBLE_ARROW"|"DASHED_LINE"|"SPRING"|"CURLY_BRACE"), labelText, showLiveDistance""")
        appendLine("""- "anglearc": vectorAClipId, vectorBClipId, angleADeg, angleBDeg, arcRadius, showLabel""")
        appendLine("""- "ode": dxExpr, dyExpr, dzExpr, startX, startY, showSlopeField""")
        appendLine("""- "vectorfield": vxExpr, vyExpr, density, normalize""")
        appendLine("""- "doubleslit": slitCount, slitSeparation (number or slider expr), wavelength (number or slider expr), waveSpeed, showIntensityGraph""")
        appendLine()
        appendLine("EXAMPLE:")
        appendLine(
            """
            {
              "title": "Animated Parabola", "durationSec": 6.0, "is3D": false,
              "sliders": [{ "name": "a", "default": 0.5, "min": -2, "max": 2, "keys": [{ "time": 0, "value": 0.5 }, { "time": 5, "value": 2.0 }] }],
              "camera": [{ "time": 0, "x": 0, "y": 0, "zoom": 1.0 }],
              "clips": [
                { "id": "grid1", "type": "grid", "start": 0, "duration": 6, "color": "blue" },
                { "id": "g1", "type": "graph", "start": 0.5, "duration": 5.5, "color": "yellow", "entry": "draw", "expression": "a*x^2" },
                { "id": "eq1", "type": "latex", "start": 0.5, "duration": 5.5, "x": 0, "y": 3.0, "color": "white", "latex": "y = {{a:1}}x^2",
                  "stages": [{ "latex": "y = a x^2", "timeOffset": 0 }, { "latex": "\\frac{dy}{dx} = 2ax", "timeOffset": 3.0 }] }
              ]
            }
            """.trimIndent()
        )
        if (userIdea.isNotBlank()) {
            appendLine()
            appendLine("SCENE REQUEST:")
            appendLine(userIdea.trim())
        }
    }
}
