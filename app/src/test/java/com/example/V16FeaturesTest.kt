package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.PricedLayoutExporter
import com.example.model.CurrencyOption
import com.example.model.DefaultData
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.ui.dashboard.CreateProjectDialog
import com.example.ui.panels.ContextualInspectorCard
import com.example.ui.panels.PriceShortlistSheetContent
import com.example.ui.theme.EasyDesignTheme
import com.example.viewmodel.EasyDesignViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V16FeaturesTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `layout exporter renders distinct valid PNG sheets with spaces and optional price shortlist`() {
    val verticalCabinet =
      LayoutObject(
        id = "cab_v",
        name = "Vertical Almirah",
        widthIn = 12,
        depthIn = 72,
        heightIn = 84,
        elevationIn = 0,
        xIn = 100,
        yIn = 10,
        color = "#92400E",
        category = "Storage",
        price = 450.0,
      )
    val horizontalDesk =
      LayoutObject(
        id = "desk_h",
        name = "Desk",
        widthIn = 48,
        depthIn = 18,
        heightIn = 30,
        elevationIn = 0,
        xIn = 12,
        yIn = 72,
        color = "#2563EB",
        category = "Work",
        price = 250.0,
      )
    val smallProject =
      LayoutProject(
        id = "p_export",
        name = "Shop Export Test",
        category = ProjectCategory.SHOP,
        room = RoomConfig(120, 120, 96),
        objects = listOf(verticalCabinet, horizontalDesk),
      )
    val manyObjects =
      (1..14).map { idx ->
        verticalCabinet.copy(id = "obj_$idx", name = "Cabinet $idx", xIn = (idx * 6) % 96, yIn = 10)
      }
    val largeProject = smallProject.copy(id = "p_export_large", objects = manyObjects)

    val layoutWithSpacesPng =
      PricedLayoutExporter.renderLayoutPng(
        project = smallProject,
        currencySymbol = "$",
        unit = MeasurementUnit.FT_IN,
        includeSpaces = true,
        includePriceShortlist = false,
      )
    val layoutNoSpacesPng =
      PricedLayoutExporter.renderLayoutPng(
        project = smallProject,
        currencySymbol = "$",
        unit = MeasurementUnit.FT_IN,
        includeSpaces = false,
        includePriceShortlist = false,
      )
    val pricedLargePng =
      PricedLayoutExporter.renderLayoutPng(
        project = largeProject,
        currencySymbol = "$",
        unit = MeasurementUnit.FT_IN,
        includeSpaces = true,
        includePriceShortlist = true,
      )
    val layoutLargePng =
      PricedLayoutExporter.renderLayoutPng(
        project = largeProject,
        currencySymbol = "$",
        unit = MeasurementUnit.FT_IN,
        includeSpaces = true,
        includePriceShortlist = false,
      )

    assertTrue("Layout-with-spaces PNG should have valid PNG signature", layoutWithSpacesPng.size > 1000)
    assertEquals(0x89.toByte(), layoutWithSpacesPng[0])
    assertTrue("Layout-without-spaces PNG should have valid PNG signature", layoutNoSpacesPng.size > 1000)
    assertEquals(0x89.toByte(), layoutNoSpacesPng[0])
    assertTrue("Priced PNG should have valid PNG signature", pricedLargePng.size > 1000)
    assertEquals(0x89.toByte(), pricedLargePng[0])

    val layoutBounds =
      android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { opts ->
        android.graphics.BitmapFactory.decodeByteArray(layoutLargePng, 0, layoutLargePng.size, opts)
      }
    val pricedBounds =
      android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { opts ->
        android.graphics.BitmapFactory.decodeByteArray(pricedLargePng, 0, pricedLargePng.size, opts)
      }
    assertEquals(1240, layoutBounds.outWidth)
    assertEquals(1754, layoutBounds.outHeight)
    assertEquals(1240, pricedBounds.outWidth)
    assertTrue("Priced shortlist PNG should expand height for 14 items", pricedBounds.outHeight > layoutBounds.outHeight)
  }

  @Test
  fun `viewmodel Select 2+ computes pairwise gaps, clears cleanly, and deletes objects`() = runTest {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE).edit().clear().commit()
    val vm = EasyDesignViewModel(app)

    val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.pairwiseGaps.collect {} }

    vm.createProject("Test Room", ProjectCategory.ROOM, 120, 120, 96, includeStarterItems = false, openImmediately = true)
    vm.createCustomObject("Desk", 48, 24, 30, 0, "#38BDF8", "Desk", saveAsPreset = false, price = 100.0)
    vm.createCustomObject("Shelf", 24, 60, 72, 0, "#A16207", "Storage", saveAsPreset = false, price = 200.0)
    val objs = vm.state.value.objects
    assertEquals(2, objs.size)

    // Move Shelf away from Desk so there is a measurable gap
    vm.moveObject(objs[0].id, 6, 6)
    vm.moveObject(objs[1].id, 90, 40)

    vm.selectObject(null)
    vm.toggleSpaceView()
    assertTrue(vm.state.value.isSpaceViewActive)

    vm.selectObject(objs[0].id)
    assertEquals(setOf(objs[0].id), vm.state.value.spaceSelectedIds)
    assertTrue(vm.pairwiseGaps.value.isEmpty())

    vm.selectObject(objs[1].id)
    assertEquals(setOf(objs[0].id, objs[1].id), vm.state.value.spaceSelectedIds)
    assertEquals(1, vm.pairwiseGaps.value.size)

    vm.clearSpaceSelection()
    assertTrue(vm.state.value.spaceSelectedIds.isEmpty())

    vm.deleteObject(objs[0].id)
    assertEquals(1, vm.state.value.objects.size)
    assertEquals(objs[1].id, vm.state.value.objects.first().id)

    val (layoutPngName, _) = vm.exportPricedLayoutPng(includeSpaces = true, includePriceShortlist = false)
    val (pricedPngName, _) = vm.exportPricedLayoutPng(includeSpaces = true, includePriceShortlist = true)
    assertTrue(layoutPngName.endsWith("_layout_spaces.png"))
    assertTrue(pricedPngName.endsWith("_priced_2d.png"))
    collectJob.cancel()
  }

  @Test
  fun `floating inspector card exposes direct delete button`() {
    var deletedId: String? = null
    val sampleObj =
      LayoutObject(
        id = "obj_42",
        name = "Showcase Counter",
        widthIn = 48,
        depthIn = 18,
        heightIn = 36,
        elevationIn = 0,
        xIn = 12,
        yIn = 12,
        color = "#0284C7",
        category = "Display",
      )

    composeTestRule.setContent {
      EasyDesignTheme(darkTheme = false) {
        ContextualInspectorCard(
          obj = sampleObj,
          measurementUnit = MeasurementUnit.FT_IN,
          currencySymbol = "$",
          isDragging = false,
          onOpenMaximizedEdit = {},
          onClose = {},
          onRotate90 = {},
          onDelete = { deletedId = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mini_delete_button").assertIsDisplayed().performClick()
    assertEquals("obj_42", deletedId)
  }

  @Test
  fun `export or share sheet asks user whether to include price shortlist`() {
    val calls = mutableListOf<Pair<Boolean, Boolean>>()
    val project =
      LayoutProject(
        id = "p_ui",
        name = "Boutique",
        category = ProjectCategory.SHOP,
        room = RoomConfig(120, 144, 96),
        objects =
          listOf(
            LayoutObject(
              id = "1",
              name = "Desk",
              widthIn = 48,
              depthIn = 20,
              heightIn = 30,
              elevationIn = 0,
              xIn = 10,
              yIn = 10,
              color = "#2563EB",
              category = "Work",
              price = 150.0,
            ),
          ),
      )

    composeTestRule.setContent {
      EasyDesignTheme(darkTheme = false) {
        PriceShortlistSheetContent(
          project = project,
          currency = CurrencyOption.USD,
          customCurrencySymbol = "$",
          activeCurrencySymbol = "$",
          detectedCurrencyInfo = "",
          unit = MeasurementUnit.FT_IN,
          onSelectCurrency = { _, _ -> },
          onDetectDeviceCurrency = {},
          onUpdateObjectPrice = { _, _ -> },
          onSavePricedPng = { spaces, shortlist -> calls.add(spaces to shortlist) },
          onSharePricedPng = { _, _ -> },
          onSavePricedPdf = { spaces, shortlist -> calls.add(spaces to shortlist) },
          onSharePricedPdf = { _, _ -> },
          onClose = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Export or Share").assertIsDisplayed()

    // Trigger Save Photo -> dialog asks whether to include Price Shortlist
    composeTestRule.onNodeWithTag("save_priced_png_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Include Price Shortlist?").assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_layout_only_export").performClick()
    assertEquals(listOf(true to false), calls)

    // Trigger Save PDF -> confirm Include Price Shortlist
    composeTestRule.onNodeWithTag("save_priced_pdf_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_include_price_shortlist").performClick()
    assertEquals(listOf(true to false, true to true), calls)
  }

  @Test
  fun `builtInPresets include new shop and studio furniture items`() {
    val names = DefaultData.builtInPresets.map { it.name }
    val expected = listOf(
      "Chair",
      "Small Sitting Stool",
      "Customer Bench",
      "Computer / POS",
      "Printer / Billing Stand",
      "Shelfed Almirah",
      "Cashier Counter",
      "Display Showcase",
    )
    expected.forEach { item ->
      assertTrue("Missing preset: $item", names.contains(item))
    }
  }

  @Test
  fun `create project dialog starts with empty room size and validates before enabling submit`() {
    var createdArgs: Triple<String, Int, Int>? = null
    composeTestRule.setContent {
      EasyDesignTheme(darkTheme = false) {
        CreateProjectDialog(
          isFirstProject = true,
          measurementUnit = MeasurementUnit.FT_IN,
          onDismiss = {},
          onCreate = { name, _, w, l, _, _ -> createdArgs = Triple(name, w, l) },
        )
      }
    }

    composeTestRule.waitForIdle()

    // No default size pre-filled; submit stays disabled
    composeTestRule.onNodeWithText("Enter room width & length", substring = true).performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_create_project_button").assertIsNotEnabled()

    // Enter valid width and length -> submit enables and creates with exact dimensions
    composeTestRule.onNodeWithTag("new_project_name_input").performScrollTo().performTextInput("Corner Tech Shop")
    composeTestRule.onNodeWithTag("new_project_width_input").performScrollTo().performTextInput("120")
    composeTestRule.onNodeWithTag("new_project_length_input").performScrollTo().performTextInput("144")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_create_project_button").assertIsEnabled().performClick()
    assertEquals(Triple("Corner Tech Shop", 120, 144), createdArgs)
  }
}
