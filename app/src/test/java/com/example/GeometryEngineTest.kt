package com.example

import com.example.data.AiClient
import com.example.data.CadExporter
import com.example.data.CadFormat
import com.example.data.CadScaleUnit
import com.example.domain.GeometryEngine
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.model.UnitFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryEngineTest {

  private val defaultRoom = RoomConfig(widthIn = 75, lengthIn = 104, wallHeightIn = 96)

  @Test
  fun `clampObjectToRoom keeps rotated objects inside room boundaries`() {
    val obj =
      LayoutObject(
        id = "desk",
        name = "Desk",
        widthIn = 48,
        depthIn = 24,
        heightIn = 30,
        elevationIn = 0,
        xIn = 60,
        yIn = 90,
        rotation = 90,
        color = "#2563EB",
        category = "Work",
      )
    val clamped = GeometryEngine.clampObjectToRoom(obj, defaultRoom)
    assertEquals(75 - 24, clamped.xIn)
    assertEquals(104 - 48, clamped.yIn)
  }

  @Test
  fun `computeClearances measures wall and neighbor gaps accurately and ignores non-overlapping overhead shelves`() {
    val desk =
      LayoutObject(
        id = "desk",
        name = "Desk",
        widthIn = 40,
        depthIn = 24,
        heightIn = 30,
        elevationIn = 0,
        xIn = 10,
        yIn = 40,
        rotation = 0,
        color = "#2563EB",
        category = "Work",
      )
    val overheadShelf =
      LayoutObject(
        id = "shelf",
        name = "Loft",
        widthIn = 40,
        depthIn = 12,
        heightIn = 14,
        elevationIn = 66,
        xIn = 10,
        yIn = 40,
        rotation = 0,
        color = "#D97706",
        category = "Overhead",
      )
    val cabinet =
      LayoutObject(
        id = "cab",
        name = "Cabinet",
        widthIn = 15,
        depthIn = 24,
        heightIn = 72,
        elevationIn = 0,
        xIn = 60,
        yIn = 40,
        rotation = 0,
        color = "#92400E",
        category = "Storage",
      )

    val clearances = GeometryEngine.computeClearances(desk, listOf(desk, overheadShelf, cabinet), defaultRoom)
    assertFalse(clearances.hasOverlap)
    assertEquals(10, clearances.left.distanceIn)
    assertEquals(10, clearances.right.distanceIn)
    assertEquals("Cabinet", clearances.right.targetLabel)
    assertEquals(40, clearances.top.distanceIn)
    assertEquals(40, clearances.bottom.distanceIn)
  }

  @Test
  fun `computeClearances flags XY and Z overlap`() {
    val a = LayoutObject("a", "Table", 30, 20, 30, 0, 10, 10, 0, "#10A37F", "Work")
    val b = LayoutObject("b", "Chair", 18, 18, 32, 0, 20, 15, 0, "#475569", "Seating")
    val clearances = GeometryEngine.computeClearances(a, listOf(a, b), defaultRoom)
    assertTrue(clearances.hasOverlap)
  }

  @Test
  fun `computePairwiseGaps computes orthogonal diagonal and overlapping gaps`() {
    val a = LayoutObject("a", "Counter", 20, 20, 36, 0, 10, 10, 0, "#0284C7", "Display")
    val b = LayoutObject("b", "Rack", 20, 20, 48, 0, 44, 10, 0, "#7C3AED", "Display")
    val c = LayoutObject("c", "Stool", 12, 12, 18, 0, 47, 34, 0, "#475569", "Seating")
    val d = LayoutObject("d", "Overlap", 12, 12, 30, 0, 15, 15, 0, "#DC2626", "Work")

    val ab = GeometryEngine.computePairwiseGaps(listOf(a, b)).single()
    assertFalse(ab.isOverlapping)
    assertEquals(14f, ab.gapIn, 0.01f)

    val ac = GeometryEngine.computePairwiseGaps(listOf(a, c)).single()
    // dx = 47 - 30 = 17, dy = 34 - 30 = 4 => hypot(17, 4) = 17.464
    assertEquals(kotlin.math.hypot(17.0, 4.0).toFloat(), ac.gapIn, 0.02f)

    val ad = GeometryEngine.computePairwiseGaps(listOf(a, d)).single()
    assertTrue(ad.isOverlapping)
    assertEquals(0f, ad.gapIn, 0.01f)
  }

  @Test
  fun `unit formatting renders imperial and metric values accurately`() {
    assertEquals("41\" (3'5\")", UnitFormat.formatClearance(41, MeasurementUnit.FT_IN))
    assertEquals("41\"", UnitFormat.formatClearance(41, MeasurementUnit.INCHES))
    assertEquals("104.1 cm", UnitFormat.formatClearance(41, MeasurementUnit.CM))
    assertEquals("1.04 m", UnitFormat.formatClearance(41, MeasurementUnit.METERS))
    assertEquals("6'3\"", UnitFormat.formatFtInCompact(75))
    assertEquals("8 ft 8 in", UnitFormat.formatFtInSpaced(104))
  }

  @Test
  fun `cad exporter produces valid DXF OBJ and SVG outputs`() {
    val project =
      LayoutProject(
        id = "p1",
        name = "Test Shop",
        category = ProjectCategory.SHOP,
        room = defaultRoom,
        objects = listOf(LayoutObject("o1", "Counter", 40, 20, 36, 0, 10, 40, 0, "#0284C7", "Display")),
      )

    val dxf = CadExporter.export(project, CadFormat.DXF_2D, CadScaleUnit.INCHES)
    assertTrue(dxf.contains("AC1015"))
    assertTrue(dxf.contains("LWPOLYLINE"))
    assertTrue(dxf.contains("FURNITURE"))
    assertTrue(dxf.trim().endsWith("EOF"))

    val obj = CadExporter.export(project, CadFormat.OBJ_3D, CadScaleUnit.METERS)
    assertTrue(obj.contains("o Room_Floor"))
    assertTrue(obj.contains("o 1_Counter"))
    assertTrue(obj.contains("\nv "))
    assertTrue(obj.contains("\nf "))

    val svg = CadExporter.export(project, CadFormat.SVG_VECTOR, CadScaleUnit.INCHES)
    assertTrue(svg.contains("<svg"))
    assertTrue(svg.contains("Counter"))
    assertTrue(svg.trim().endsWith("</svg>"))
  }

  @Test
  fun `ai config defaults to offline mode with zero keys and supports OpenRouter configuration`() {
    val defaultAi = com.example.model.AiConfig()
    assertEquals(com.example.model.AiProviderType.NONE, defaultAi.providerType)
    assertFalse(defaultAi.isProviderSelected())
    assertFalse(defaultAi.hasUsableKey())
    assertEquals("", defaultAi.effectiveApiKey())

    val openRouterAi =
      defaultAi.copy(
        providerType = com.example.model.AiProviderType.OPENROUTER_FREE,
        baseUrl = com.example.model.AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
        modelId = "openrouter/free",
        customApiKey = "sk-or-v1-test123",
      )
    assertTrue(openRouterAi.isProviderSelected())
    assertEquals("sk-or-v1-test123", openRouterAi.effectiveApiKey())
    assertTrue(openRouterAi.hasUsableKey())
    assertTrue(openRouterAi.isReady())

    val starters = com.example.model.DefaultData.starterProjects()
    assertTrue(starters.any { it.category == ProjectCategory.SHOP })
    assertTrue(starters.any { it.category == ProjectCategory.ROOM })
    assertTrue(starters.any { it.category == ProjectCategory.HOUSE })

    val catalogIds = com.example.model.OpenRouterFreeCatalog.freeModels.map { it.first }
    assertTrue(catalogIds.contains("openrouter/free"))
    assertTrue(catalogIds.all { it == "openrouter/free" || it.endsWith(":free") })

    val cleaned = AiClient.stripThinkBlocks("<think>reasoning steps</think>\nPlaced counter safely.")
    assertEquals("Placed counter safely.", cleaned)
  }

  @Test
  fun `computeOverallSpaceMetrics computes exact footprint union free area tightest gap and overlaps`() {
    val room = RoomConfig(widthIn = 100, lengthIn = 100, wallHeightIn = 96) // 10,000 sq in
    // Object A covers [10..50] x [10..30] = 800 sq in
    val a = LayoutObject("a", "Counter", 40, 20, 36, 0, 10, 10, 0, "#0284C7", "Display", price = 250.0)
    // Object B covers [30..70] x [10..30] = 800 sq in, overlaps A on [30..50] x [10..30] = 400 sq in
    // Union of A and B = [10..70] x [10..30] = 1,200 sq in (NOT 1,600 sq in)
    val b = LayoutObject("b", "Rack", 40, 20, 48, 0, 30, 10, 0, "#7C3AED", "Display", price = 150.0)
    // Object C sits 8" below A/B at [10..30] x [38..58] = 400 sq in, 0 overlaps with A/B
    val c = LayoutObject("c", "Stool", 20, 20, 18, 0, 10, 38, 0, "#475569", "Seating", price = 75.5)

    val objs = listOf(a, b, c)
    val clearances = GeometryEngine.computeAllClearances(objs, room)
    val metrics = GeometryEngine.computeOverallSpaceMetrics(objs, room, clearances)

    assertEquals(10_000, metrics.totalAreaSqIn)
    assertEquals(1_600, metrics.occupiedAreaSqIn)
    assertEquals(8_400, metrics.freeAreaSqIn)
    assertEquals(84, metrics.freePercent)
    assertEquals(8, metrics.tightestGapIn)
    assertEquals(2, metrics.overlapCount) // A & B each flag an overlap
  }

  @Test
  fun `unit area and price formatting format currencies and room areas accurately`() {
    val state = com.example.model.EasyDesignState(
      currency = com.example.model.CurrencyOption.INR,
    )
    assertEquals("₹", state.activeCurrencySymbol)
    assertEquals("₹1,250", UnitFormat.formatPrice(1250.0, state.activeCurrencySymbol))
    assertEquals("₹75.50", UnitFormat.formatPrice(75.5, state.activeCurrencySymbol))

    val customState = state.copy(
      currency = com.example.model.CurrencyOption.CUSTOM,
      customCurrencySymbol = "CAD$",
    )
    assertEquals("CAD$", customState.activeCurrencySymbol)

    assertEquals("69.4 sq ft", UnitFormat.formatArea(10_000, MeasurementUnit.FT_IN))
    assertEquals("10000 sq in", UnitFormat.formatArea(10_000, MeasurementUnit.INCHES))
    assertEquals("6.45 sq m", UnitFormat.formatArea(10_000, MeasurementUnit.METERS))
  }

  @Test
  fun `initial EasyDesignState starts without pre-created projects`() {
    val initial = com.example.model.EasyDesignState()
    assertTrue(initial.projects.isEmpty())
    assertEquals("", initial.activeProjectId)
    assertTrue(initial.objects.isEmpty())
    assertFalse(initial.hasCompletedWelcome)
  }

  @Test
  fun `ai extractJsonObjectWithObjects extracts nested layout JSON and ignores prose braces`() {
    val proseWithBraces =
      """
      Consider this compact shop {note: 30in aisle}: {"title": "Mini Shop", "room": {"widthIn": 80, "lengthIn": 100, "wallHeightIn": 96}, "objects": [{"name": "Counter", "widthIn": 40, "depthIn": 20}]} Enjoy!
      """.trimIndent()
    val extracted = AiClient.extractJsonObjectWithObjects(proseWithBraces)
    assertNotNull(extracted)
    assertTrue(extracted!!.startsWith("{\"title\": \"Mini Shop\""))
    assertTrue(extracted.endsWith("]}"))
  }

  @Test
  fun `computeWallEndings measures straight distances to all 4 room walls ignoring neighbors`() {
    val target = LayoutObject("t", "Desk", 30, 20, 30, 0, 15, 25, 0, "#2563EB", "Work")
    val blocker = LayoutObject("b", "Cabinet", 10, 20, 72, 0, 50, 25, 0, "#92400E", "Storage")
    val endings = GeometryEngine.computeWallEndings(target, defaultRoom)
    assertEquals(15, endings.left.distanceIn)
    assertEquals("Left Wall", endings.left.targetLabel)
    assertEquals(75 - 45, endings.right.distanceIn) // ignores blocker at x=50
    assertEquals("Right Wall", endings.right.targetLabel)
    assertEquals(25, endings.top.distanceIn)
    assertEquals(104 - 45, endings.bottom.distanceIn)
    assertNotNull(GeometryEngine.computeClearances(target, listOf(target, blocker), defaultRoom))
  }

  @Test
  fun `computeGapsToOthers returns gap from target to every other object`() {
    val a = LayoutObject("a", "Counter", 20, 20, 36, 0, 10, 10, 0, "#0284C7", "Display")
    val b = LayoutObject("b", "Rack", 20, 20, 48, 0, 40, 10, 0, "#7C3AED", "Display")
    val c = LayoutObject("c", "Stool", 12, 12, 18, 0, 10, 50, 0, "#475569", "Seating")

    val gaps = GeometryEngine.computeGapsToOthers(a, listOf(a, b, c))
    assertEquals(2, gaps.size)
    val toB = gaps.first { it.idB == "b" }
    val toC = gaps.first { it.idB == "c" }
    assertEquals(10f, toB.gapIn, 0.01f)
    assertEquals(20f, toC.gapIn, 0.01f)
  }

  @Test
  fun `all 16 door and shutter types have unique non-blank labels and short labels`() {
    val types = com.example.model.DoorSwingType.entries
    assertEquals(16, types.size)
    assertTrue(types.all { it.label.isNotBlank() && it.shortLabel.isNotBlank() })
    assertEquals(16, types.map { it.shortLabel }.toSet().size)
  }

  @Test
  fun `shutter config clamps box dimensions and open percent and computes clear opening`() {
    val room = RoomConfig(widthIn = 96, lengthIn = 120, wallHeightIn = 96)
    val raw =
      com.example.model.ShutterConfig(
        wall = com.example.model.WallSide.FRONT,
        offsetIn = 10,
        widthIn = 60,
        heightIn = 80,
        swingType = com.example.model.DoorSwingType.ROLL_UP,
        mountSide = com.example.model.ShutterMountSide.INSIDE,
        boxType = com.example.model.ShutterBoxType.SQUARE_BOX,
        boxDepthIn = 40,
        boxHeightIn = 2,
        openPercent = 150,
      )
    val clamped = GeometryEngine.clampShutterToRoom(raw, room)
    assertEquals(24, clamped.boxDepthIn)
    assertEquals(6, clamped.boxHeightIn)
    assertEquals(100, clamped.openPercent)
    assertTrue(clamped.hasVisibleBox)
    assertEquals(80, clamped.openClearanceHeightIn)

    val halfOpenNoBox =
      clamped.copy(boxType = com.example.model.ShutterBoxType.NONE, openPercent = 50)
    assertFalse(halfOpenNoBox.hasVisibleBox)
    assertEquals(40, halfOpenNoBox.openClearanceHeightIn)
    assertEquals(30, halfOpenNoBox.openClearanceWidthIn)
  }
}
