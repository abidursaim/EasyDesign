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
  fun `ai config defaults to zero-key built-in free AI and supports OpenRouter key and starter projects`() {
    val defaultAi = com.example.model.AiConfig()
    assertEquals(com.example.model.AiProviderType.BUILTIN_FREE, defaultAi.providerType)
    assertEquals("gemini-4-hydrogen", defaultAi.modelId)
    assertTrue(defaultAi.hasUsableKey())

    val openRouterAi =
      defaultAi.copy(
        providerType = com.example.model.AiProviderType.OPENROUTER_FREE,
        baseUrl = com.example.model.AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
        modelId = "openrouter/free",
        customApiKey = "sk-or-v1-test123",
      )
    assertEquals("sk-or-v1-test123", openRouterAi.effectiveApiKey())
    assertTrue(openRouterAi.hasUsableKey())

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
}
