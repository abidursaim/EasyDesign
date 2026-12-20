package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class WallSide(val label: String) {
  FRONT("Front (Bottom)"),
  BACK("Back (Top)"),
  LEFT("Left"),
  RIGHT("Right"),
}

enum class DoorSwingType(val label: String, val shortLabel: String) {
  ROLL_UP("Roll-Up Shutter", "Shutter"),
  PERFORATED_ROLL_UP("Perforated Shutter", "Perf."),
  TRANSPARENT_ROLL_UP("Clear Roll Shutter", "Clear Roll"),
  SECTIONAL_OVERHEAD("Sectional Overhead", "Sectional"),
  COLLAPSIBLE_GATE("Collapsible Grille", "Grille"),
  ACCORDION_SECURITY("Accordion Gate", "Accordion"),
  INWARD_LEFT("Normal Door (In-Left)", "Door In-L"),
  INWARD_RIGHT("Normal Door (In-Right)", "Door In-R"),
  OUTWARD_LEFT("Normal Door (Out-Left)", "Door Out-L"),
  OUTWARD_RIGHT("Normal Door (Out-Right)", "Door Out-R"),
  DOUBLE_SWING("Double Swing Door", "Double"),
  SLIDING("Sliding Door", "Slider"),
  DOUBLE_SLIDER("Double Glass Slider", "2x Slider"),
  GLASS_SWING("Glass Shop Door", "Glass"),
  BI_FOLD("Folding / Bi-Fold", "Bi-Fold"),
  ARCHWAY("Open Archway", "Archway");

  val isRollUpFamily: Boolean
    get() =
      this == ROLL_UP ||
        this == PERFORATED_ROLL_UP ||
        this == TRANSPARENT_ROLL_UP ||
        this == SECTIONAL_OVERHEAD

  val isShutterOrGate: Boolean
    get() = isRollUpFamily || this == COLLAPSIBLE_GATE || this == ACCORDION_SECURITY
}

enum class ShutterMountSide(val label: String, val shortLabel: String) {
  OUTSIDE("Outside Shop", "Out"),
  INSIDE("Inside Shop", "In"),
  FLUSH("Flush (In-Wall)", "Flush"),
}

enum class ShutterBoxType(val label: String, val shortLabel: String) {
  EXPOSED_DRUM("Exposed Drum", "Drum"),
  SQUARE_BOX("Square Box / Hood", "Box"),
  RECESSED_LINTEL("Concealed Lintel", "Hidden"),
  NONE("No Box (Open)", "No Box"),
}

enum class ShutterColor(val label: String, val r: Float, val g: Float, val b: Float) {
  SILVER("Galvanized", 0.80f, 0.83f, 0.86f),
  CHARCOAL("Charcoal", 0.34f, 0.37f, 0.41f),
  WHITE("White", 0.92f, 0.93f, 0.94f),
  BRONZE("Bronze", 0.48f, 0.36f, 0.27f),
  BLUE("Shop Blue", 0.24f, 0.44f, 0.64f),
}

enum class ClearanceMode(val label: String) {
  OFF("Off"),
  SELECTED("Nearest"),
  TO_WALLS("To Endings"),
  ALL_GAPS("All"),
}

enum class ViewMode(val label: String) {
  PLAN_2D("2D"),
  VIEW_3D("3D"),
  SPLIT("Split"),
}

enum class CameraPreset(val label: String) {
  ISOMETRIC("Isometric"),
  TOP_DOWN("Top-Down"),
  EYE_LEVEL("Eye-Level"),
  FRONT_ENTRANCE("Entrance"),
}

enum class AppScreen {
  WELCOME,
  DASHBOARD,
  EDITOR,
}

enum class ProjectCategory(
  val label: String,
  val defaultRoom: RoomConfig,
  val defaultShutter: ShutterConfig,
) {
  SHOP(
    label = "Shop",
    defaultRoom = RoomConfig(widthIn = 75, lengthIn = 104, wallHeightIn = 96),
    defaultShutter = ShutterConfig(WallSide.FRONT, 18, 36, 84, DoorSwingType.ROLL_UP),
  ),
  ROOM(
    label = "Room",
    defaultRoom = RoomConfig(widthIn = 120, lengthIn = 144, wallHeightIn = 102),
    defaultShutter = ShutterConfig(WallSide.FRONT, 42, 36, 84, DoorSwingType.INWARD_LEFT),
  ),
  HOUSE(
    label = "House",
    defaultRoom = RoomConfig(widthIn = 240, lengthIn = 300, wallHeightIn = 108),
    defaultShutter = ShutterConfig(WallSide.FRONT, 96, 42, 84, DoorSwingType.INWARD_RIGHT),
  ),
  OFFICE(
    label = "Office",
    defaultRoom = RoomConfig(widthIn = 144, lengthIn = 168, wallHeightIn = 102),
    defaultShutter = ShutterConfig(WallSide.FRONT, 54, 36, 84, DoorSwingType.SLIDING),
  ),
  KITCHEN(
    label = "Kitchen",
    defaultRoom = RoomConfig(widthIn = 108, lengthIn = 132, wallHeightIn = 96),
    defaultShutter = ShutterConfig(WallSide.FRONT, 36, 36, 84, DoorSwingType.SLIDING),
  ),
}

data class LayoutProject(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val category: ProjectCategory = ProjectCategory.ROOM,
  val room: RoomConfig = category.defaultRoom,
  val shutter: ShutterConfig = category.defaultShutter,
  val objects: List<LayoutObject> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class BackupSnapshotMeta(
  val id: String,
  val label: String,
  val timestampMillis: Long,
  val encrypted: Boolean,
  val projectCount: Int,
  val sizeBytes: Long,
  val isAuto: Boolean = false,
)

data class AutoBackupConfig(
  val enabled: Boolean = false,
  val intervalMinutes: Int = 15, // 0 = every change (debounced), 5, 15, 60
  val keepMaxCount: Int = 10,
  val lastBackupMillis: Long = 0L,
  val folderUri: String = "",
  val folderLabel: String = "",
)

data class RoomConfig(
  val widthIn: Int = 75,      // Default 6 ft 3 in
  val lengthIn: Int = 104,    // Default 8 ft 8 in
  val wallHeightIn: Int = 96, // 8 ft ceiling
)

data class ShutterConfig(
  val wall: WallSide = WallSide.FRONT,
  val offsetIn: Int = 18,
  val widthIn: Int = 36,
  val heightIn: Int = 84,
  val swingType: DoorSwingType = DoorSwingType.ROLL_UP,
  val mountSide: ShutterMountSide = ShutterMountSide.OUTSIDE,
  val boxType: ShutterBoxType = ShutterBoxType.EXPOSED_DRUM,
  val boxDepthIn: Int = 10,
  val boxHeightIn: Int = 12,
  val openPercent: Int = 55,
  val hasSideGuides: Boolean = true,
  val hasThresholdStrip: Boolean = true,
  val hasWicketDoor: Boolean = false,
  val color: ShutterColor = ShutterColor.SILVER,
) {
  val hasVisibleBox: Boolean
    get() =
      swingType.isRollUpFamily &&
        (boxType == ShutterBoxType.EXPOSED_DRUM || boxType == ShutterBoxType.SQUARE_BOX)

  val openClearanceHeightIn: Int
    get() = ((heightIn * openPercent.coerceIn(0, 100)) / 100f).toInt()

  val openClearanceWidthIn: Int
    get() = ((widthIn * openPercent.coerceIn(0, 100)) / 100f).toInt()
}

data class LayoutObject(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val widthIn: Int,
  val depthIn: Int,
  val heightIn: Int,
  val elevationIn: Int,
  val xIn: Int,
  val yIn: Int,
  val rotation: Int = 0, // 0, 90, 180, 270
  val color: String,
  val category: String,
  val price: Double = 0.0,
) {
  val effectiveWidthIn: Int
    get() = if ((rotation % 180 + 180) % 180 == 90) depthIn else widthIn

  val effectiveDepthIn: Int
    get() = if ((rotation % 180 + 180) % 180 == 90) widthIn else depthIn

  val rightIn: Int
    get() = xIn + effectiveWidthIn

  val bottomIn: Int
    get() = yIn + effectiveDepthIn

  val topZIn: Int
    get() = elevationIn + heightIn
}

data class ObjectPreset(
  val id: String,
  val name: String,
  val widthIn: Int,
  val depthIn: Int,
  val heightIn: Int,
  val elevationIn: Int,
  val color: String,
  val category: String,
  val isCustom: Boolean = false,
  val defaultPrice: Double = 0.0,
)

data class ClearanceGap(
  val direction: Direction,
  val distanceIn: Int,
  val startX: Float,
  val startY: Float,
  val endX: Float,
  val endY: Float,
  val targetLabel: String,
)

enum class Direction(val shortLabel: String) {
  LEFT("Left"),
  RIGHT("Right"),
  TOP("Top"),
  BOTTOM("Bottom"),
}

enum class MeasurementUnit(val shortLabel: String, val fullLabel: String) {
  FT_IN("ft/in", "Feet & Inches (ft'in\")"),
  INCHES("in", "Inches (in)"),
  CM("cm", "Centimeters (cm)"),
  METERS("m", "Meters (m)"),
}

data class PairwiseGap(
  val idA: String,
  val idB: String,
  val nameA: String,
  val nameB: String,
  val gapIn: Float,
  val dxIn: Int,
  val dyIn: Int,
  val startX: Float,
  val startY: Float,
  val endX: Float,
  val endY: Float,
  val isOverlapping: Boolean,
)

data class ObjectClearances(
  val objectId: String,
  val left: ClearanceGap,
  val right: ClearanceGap,
  val top: ClearanceGap,
  val bottom: ClearanceGap,
  val hasOverlap: Boolean,
) {
  val all: List<ClearanceGap>
    get() = listOf(left, right, top, bottom)
}

enum class CurrencyOption(val symbol: String, val label: String) {
  USD("$", "USD ($)"),
  INR("₹", "INR (₹)"),
  EUR("€", "EUR (€)"),
  GBP("£", "GBP (£)"),
  BDT("৳", "BDT (৳)"),
  JPY("¥", "JPY (¥)"),
  CUSTOM("$", "Custom"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

data class OverallSpaceMetrics(
  val totalAreaSqIn: Int,
  val occupiedAreaSqIn: Int,
  val freeAreaSqIn: Int,
  val freePercent: Int,
  val tightestGapIn: Int?,
  val overlapCount: Int,
)

data class EasyDesignState(
  val currentScreen: AppScreen = AppScreen.WELCOME,
  val hasCompletedWelcome: Boolean = false,
  val projects: List<LayoutProject> = emptyList(),
  val activeProjectId: String = "",
  val room: RoomConfig = RoomConfig(),
  val shutter: ShutterConfig = ShutterConfig(),
  val objects: List<LayoutObject> = emptyList(),
  val customPresets: List<ObjectPreset> = emptyList(),
  val selectedObjectId: String? = null,
  val isSpaceViewActive: Boolean = false,
  val isOverallSpaceActive: Boolean = false,
  val spaceSelectedIds: Set<String> = emptySet(),
  val revealedSpaceObjectIds: Set<String> = emptySet(),
  val measurementUnit: MeasurementUnit = MeasurementUnit.FT_IN,
  val currency: CurrencyOption = CurrencyOption.USD,
  val customCurrencySymbol: String = "$",
  val detectedCurrencyInfo: String = "",
  val viewMode: ViewMode = ViewMode.PLAN_2D,
  val clearanceMode: ClearanceMode = ClearanceMode.SELECTED,
  val snap1Inch: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val isDarkTheme: Boolean = false,
  val dismissedGuideBanner: Boolean = false,
  val showFloatingAiButton: Boolean = true,
  val hasInteracted: Boolean = false,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val cameraPreset: CameraPreset = CameraPreset.ISOMETRIC,
  val cameraPresetTrigger: Int = 0,
  val statusMessage: String? = null,
) {
  val activeProject: LayoutProject?
    get() = projects.find { it.id == activeProjectId } ?: projects.firstOrNull()

  val activeCurrencySymbol: String
    get() =
      if (currency == CurrencyOption.CUSTOM) customCurrencySymbol.trim().ifBlank { "$" }
      else currency.symbol
}

object UnitFormat {
  fun inchesToFeetAndInches(totalInches: Int): Pair<Int, Int> {
    val clamped = totalInches.coerceAtLeast(0)
    return clamped / 12 to clamped % 12
  }

  fun feetAndInchesToTotal(feet: Int, inches: Int): Int {
    return (feet.coerceAtLeast(0) * 12) + inches.coerceIn(0, 11)
  }

  fun formatFtInCompact(totalInches: Int): String {
    val (ft, rem) = inchesToFeetAndInches(totalInches)
    return "${ft}'${rem}\""
  }

  fun formatFtInSpaced(totalInches: Int): String {
    val (ft, rem) = inchesToFeetAndInches(totalInches)
    return "$ft ft $rem in"
  }

  fun formatDimension(inches: Int, unit: MeasurementUnit): String {
    val clamped = inches.coerceAtLeast(0)
    return when (unit) {
      MeasurementUnit.FT_IN -> formatFtInCompact(clamped)
      MeasurementUnit.INCHES -> "$clamped\""
      MeasurementUnit.CM -> "${kotlin.math.round(clamped * 2.54f).toInt()} cm"
      MeasurementUnit.METERS -> String.format("%.2f m", clamped * 0.0254f)
    }
  }

  fun formatClearance(inches: Int, unit: MeasurementUnit = MeasurementUnit.FT_IN): String {
    val clamped = inches.coerceAtLeast(0)
    return when (unit) {
      MeasurementUnit.FT_IN -> "$clamped\" (${formatFtInCompact(clamped)})"
      MeasurementUnit.INCHES -> "$clamped\""
      MeasurementUnit.CM -> "${String.format("%.1f", clamped * 2.54f).removeSuffix(".0")} cm"
      MeasurementUnit.METERS -> String.format("%.2f m", clamped * 0.0254f)
    }
  }

  fun formatClearanceCompact(inches: Float, unit: MeasurementUnit): String {
    val clamped = inches.coerceAtLeast(0f)
    val roundedIn = kotlin.math.round(clamped).toInt()
    return when (unit) {
      MeasurementUnit.FT_IN -> {
        if (kotlin.math.abs(clamped - roundedIn) < 0.1f) "$roundedIn\" (${formatFtInCompact(roundedIn)})"
        else "${String.format("%.1f", clamped)}\""
      }
      MeasurementUnit.INCHES -> {
        if (kotlin.math.abs(clamped - roundedIn) < 0.1f) "$roundedIn\""
        else "${String.format("%.1f", clamped)}\""
      }
      MeasurementUnit.CM -> "${String.format("%.1f", clamped * 2.54f).removeSuffix(".0")} cm"
      MeasurementUnit.METERS -> String.format("%.2f m", clamped * 0.0254f)
    }
  }

  fun formatObjectSizeTag(wIn: Int, dIn: Int, unit: MeasurementUnit): String {
    return when (unit) {
      MeasurementUnit.FT_IN, MeasurementUnit.INCHES -> "${wIn}\"×${dIn}\""
      MeasurementUnit.CM -> "${kotlin.math.round(wIn * 2.54f).toInt()}×${kotlin.math.round(dIn * 2.54f).toInt()}cm"
      MeasurementUnit.METERS -> "${String.format("%.2f", wIn * 0.0254f)}×${String.format("%.2f", dIn * 0.0254f)}m"
    }
  }

  fun formatRoomSizeBadge(wIn: Int, lIn: Int, unit: MeasurementUnit): String {
    return "${formatDimension(wIn, unit)} × ${formatDimension(lIn, unit)}"
  }

  fun formatArea(sqIn: Int, unit: MeasurementUnit): String {
    val safe = sqIn.coerceAtLeast(0)
    return when (unit) {
      MeasurementUnit.FT_IN -> String.format("%.1f sq ft", safe / 144.0)
      MeasurementUnit.INCHES -> "$safe sq in"
      MeasurementUnit.CM -> String.format("%.1f sq m", safe * 0.00064516)
      MeasurementUnit.METERS -> String.format("%.2f sq m", safe * 0.00064516)
    }
  }

  fun formatPrice(amount: Double, symbol: String): String {
    val safe = amount.coerceAtLeast(0.0)
    val sym = symbol.ifBlank { "$" }
    val whole = safe.toLong()
    val formatted =
      if (kotlin.math.abs(safe - whole.toDouble()) < 0.005) {
        String.format("%,d", whole)
      } else {
        String.format("%,.2f", safe)
      }
    return "$sym$formatted"
  }

  fun parseHexColor(hex: String, fallback: Color = Color(0xFF3B82F6)): Color {
    return try {
      val clean = hex.removePrefix("#")
      val value = clean.toLong(16)
      when (clean.length) {
        6 -> Color((0xFF000000L or value).toInt())
        8 -> Color(value.toInt())
        else -> fallback
      }
    } catch (_: Exception) {
      fallback
    }
  }
}

object DefaultData {
  val swatchPalette =
    listOf(
      "#10A37F", // Emerald
      "#2563EB", // Cobalt
      "#D97706", // Amber
      "#7C3AED", // Violet
      "#DC2626", // Crimson
      "#059669", // Jade
      "#475569", // Slate
      "#DB2777", // Rose
      "#0284C7", // Sky
      "#92400E", // Walnut
    )

  val builtInPresets =
    listOf(
      ObjectPreset("preset_table", "Table", 48, 24, 30, 0, "#10A37F", "Work"),
      ObjectPreset("preset_desk", "Desk", 48, 24, 30, 0, "#2563EB", "Work"),
      ObjectPreset("preset_chair", "Chair", 20, 20, 34, 0, "#475569", "Seating"),
      ObjectPreset("preset_stool", "Small Sitting Stool", 14, 14, 18, 0, "#64748B", "Seating"),
      ObjectPreset("preset_bench", "Customer Bench", 44, 16, 18, 0, "#059669", "Seating"),
      ObjectPreset("preset_computer", "Computer / POS", 24, 16, 18, 30, "#0EA5E9", "Tech"),
      ObjectPreset("preset_printer_stand", "Printer / Billing Stand", 20, 18, 30, 0, "#6366F1", "Tech"),
      ObjectPreset("preset_almirah", "Almirah / Cabinet", 36, 18, 72, 0, "#92400E", "Storage"),
      ObjectPreset("preset_shelfed_almirah", "Shelfed Almirah", 36, 16, 78, 0, "#B45309", "Storage"),
      ObjectPreset("preset_glass_counter", "Glass Counter", 48, 20, 36, 0, "#0284C7", "Display"),
      ObjectPreset("preset_cashier_counter", "Cashier Counter", 42, 22, 40, 0, "#0F766E", "Shop"),
      ObjectPreset("preset_display_showcase", "Display Showcase", 48, 18, 72, 0, "#0369A1", "Display"),
      ObjectPreset("preset_wall_rack", "Wall Rack", 36, 12, 48, 24, "#7C3AED", "Display"),
      ObjectPreset("preset_fridge", "Fridge / Cooler", 24, 24, 66, 0, "#059669", "Appliance"),
      ObjectPreset("preset_wall_shelf", "Wall Shelf / Loft", 48, 14, 14, 66, "#D97706", "Overhead"),
      ObjectPreset("preset_pegboard", "Pegboard", 36, 4, 36, 36, "#DB2777", "Display"),
    )

  fun starterObjects(): List<LayoutObject> =
    listOf(
      LayoutObject(
        id = "obj_starter_counter",
        name = "Glass Counter",
        widthIn = 46,
        depthIn = 18,
        heightIn = 36,
        elevationIn = 0,
        xIn = 4,
        yIn = 42,
        rotation = 0,
        color = "#0284C7",
        category = "Display",
      ),
      LayoutObject(
        id = "obj_starter_almirah",
        name = "Almirah / Cabinet",
        widthIn = 36,
        depthIn = 18,
        heightIn = 72,
        elevationIn = 0,
        xIn = 36,
        yIn = 3,
        rotation = 0,
        color = "#92400E",
        category = "Storage",
      ),
      LayoutObject(
        id = "obj_starter_shelf",
        name = "Wall Shelf / Loft",
        widthIn = 48,
        depthIn = 12,
        heightIn = 14,
        elevationIn = 66,
        xIn = 4,
        yIn = 3,
        rotation = 0,
        color = "#D97706",
        category = "Overhead",
      ),
    )

  fun starterProjects(): List<LayoutProject> {
    val now = 1765810000000L
    return listOf(
      LayoutProject(
        id = "proj_starter_shop",
        name = "Corner Retail Shop",
        category = ProjectCategory.SHOP,
        room = RoomConfig(widthIn = 75, lengthIn = 104, wallHeightIn = 96),
        shutter = ShutterConfig(WallSide.FRONT, 18, 36, 84, DoorSwingType.ROLL_UP),
        objects = starterObjects(),
        updatedAtMillis = now,
      ),
      LayoutProject(
        id = "proj_starter_room",
        name = "Bedroom & Study Studio",
        category = ProjectCategory.ROOM,
        room = RoomConfig(widthIn = 120, lengthIn = 144, wallHeightIn = 102),
        shutter = ShutterConfig(WallSide.FRONT, 42, 36, 84, DoorSwingType.INWARD_LEFT),
        objects = listOf(
          LayoutObject("room_bed", "Single Bed / Sofa", 74, 38, 22, 0, 6, 8, 0, "#10A37F", "Seating"),
          LayoutObject("room_desk", "Study Desk", 48, 24, 30, 0, 68, 92, 0, "#2563EB", "Work"),
          LayoutObject("room_chair", "Desk Chair", 18, 18, 32, 0, 82, 68, 0, "#475569", "Seating"),
          LayoutObject("room_almirah", "Wardrobe Almirah", 36, 20, 76, 0, 80, 6, 0, "#92400E", "Storage"),
          LayoutObject("room_shelf", "Floating Book Shelf", 42, 12, 14, 56, 6, 60, 90, "#D97706", "Overhead"),
        ),
        updatedAtMillis = now - 3_600_000L,
      ),
      LayoutProject(
        id = "proj_starter_house",
        name = "Family House Living Plan",
        category = ProjectCategory.HOUSE,
        room = RoomConfig(widthIn = 240, lengthIn = 300, wallHeightIn = 108),
        shutter = ShutterConfig(WallSide.FRONT, 96, 42, 84, DoorSwingType.INWARD_RIGHT),
        objects = listOf(
          LayoutObject("house_sofa", "L-Lounge Seating", 84, 34, 32, 0, 14, 180, 0, "#2563EB", "Seating"),
          LayoutObject("house_coffee", "Center Table", 44, 24, 18, 0, 34, 140, 0, "#D97706", "Work"),
          LayoutObject("house_dining", "Dining Table", 72, 36, 30, 0, 148, 120, 0, "#10A37F", "Work"),
          LayoutObject("house_fridge", "Refrigerator", 32, 30, 70, 0, 202, 10, 0, "#059669", "Appliance"),
          LayoutObject("house_counter", "Kitchen Counter", 96, 24, 36, 0, 96, 8, 0, "#0284C7", "Display"),
          LayoutObject("house_console", "Storage Credenza", 60, 18, 34, 0, 12, 22, 0, "#92400E", "Storage"),
        ),
        updatedAtMillis = now - 86_400_000L,
      ),
      LayoutProject(
        id = "proj_starter_office",
        name = "Compact Creator Office",
        category = ProjectCategory.OFFICE,
        room = RoomConfig(widthIn = 144, lengthIn = 168, wallHeightIn = 102),
        shutter = ShutterConfig(WallSide.FRONT, 54, 36, 84, DoorSwingType.SLIDING),
        objects = listOf(
          LayoutObject("off_desk", "Workstation Desk", 60, 28, 30, 0, 42, 20, 0, "#2563EB", "Work"),
          LayoutObject("off_chair", "Task Chair", 20, 20, 34, 0, 62, 54, 0, "#475569", "Seating"),
          LayoutObject("off_rack", "Gear Rack", 48, 18, 66, 0, 6, 96, 0, "#7C3AED", "Display"),
          LayoutObject("off_cab", "File Cabinet", 24, 20, 48, 0, 114, 20, 0, "#92400E", "Storage"),
        ),
        updatedAtMillis = now - 172_800_000L,
      ),
    )
  }
}
