package com.example

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.model.QrComplexityOption
import com.example.model.QrResolutionOption
import com.example.qr.QrGenerator
import com.example.ui.QrPreviewState
import com.example.ui.QuickQrViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `app name matches QuickQR`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("QuickQR", appName)
    }

    @Test
    fun `export bitmap matches exact requested resolution and scanner-safe contrast`() = runTest {
        val bitmap512 = QrGenerator.generateExportBitmap(
            content = "https://example.com",
            complexityOption = QrComplexityOption.LOW,
            resolutionOption = QrResolutionOption.LOW
        )
        assertEquals(512, bitmap512.width)
        assertEquals(512, bitmap512.height)
        assertEquals(Color.WHITE, bitmap512.getPixel(0, 0))
        bitmap512.recycle()

        val bitmap1024 = QrGenerator.generateExportBitmap(
            content = "Halo Dunia QuickQR",
            complexityOption = QrComplexityOption.HIGH,
            resolutionOption = QrResolutionOption.MEDIUM
        )
        assertEquals(1024, bitmap1024.width)
        assertEquals(1024, bitmap1024.height)
        assertEquals(Color.WHITE, bitmap1024.getPixel(0, 0))
        bitmap1024.recycle()
    }

    @Test
    fun `complexity level dynamically scales QR matrix modules between Low and High`() = runTest(testDispatcher) {
        val sampleUrl = "https://developer.android.com/jetpack/compose/documentation"
        val lowPreview = QrGenerator.generatePreview(
            content = sampleUrl,
            complexityOption = QrComplexityOption.LOW,
            dispatcher = testDispatcher
        )
        val highPreview = QrGenerator.generatePreview(
            content = sampleUrl,
            complexityOption = QrComplexityOption.HIGH,
            dispatcher = testDispatcher
        )

        assertTrue(
            "Expected HIGH error correction (${highPreview.matrixModules}) to have more modules than LOW (${lowPreview.matrixModules})",
            highPreview.matrixModules > lowPreview.matrixModules
        )
        lowPreview.bitmap.recycle()
        highPreview.bitmap.recycle()
    }

    @Test
    fun `clipboard banner truncates at 28 chars and complexity change regenerates QR`() = runTest(testDispatcher) {
        val viewModel = QuickQrViewModel(testDispatcher)
        val longLink = "https://developer.android.com/jetpack/compose/documentation"
        viewModel.refreshClipboard(longLink)

        val bannerPreview = viewModel.uiState.value.clipboardBannerPreview
        assertEquals(28, bannerPreview?.length)
        assertTrue(bannerPreview?.endsWith("…") == true)

        viewModel.pasteFromClipboard(longLink)
        advanceUntilIdle()

        assertEquals(longLink, viewModel.uiState.value.inputText)
        assertTrue(viewModel.uiState.value.isLink)
        assertNull(viewModel.uiState.value.clipboardBannerPreview)
        val mediumState = viewModel.uiState.value.previewState as QrPreviewState.Ready

        viewModel.selectComplexity(QrComplexityOption.HIGH)
        advanceUntilIdle()
        val highState = viewModel.uiState.value.previewState as QrPreviewState.Ready
        assertTrue(highState.preview.matrixModules >= mediumState.preview.matrixModules)

        viewModel.clearInput()
        assertFalse(viewModel.uiState.value.hasContent)
        assertTrue(viewModel.uiState.value.previewState is QrPreviewState.Empty)
    }
}
