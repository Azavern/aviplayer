package com.azavern.aviplayer.ui.customization

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azavern.aviplayer.ui.customization.components.CustomizationScreen
import com.azavern.aviplayer.ui.theme.AppTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Layar kustomisasi player (Milestone 7): editor gaya judul dan
 * penukar posisi tombol. Tema mengikuti konfigurasi berjalan dari
 * SettingsRepository lewat CustomizationViewModel.
 */
@AndroidEntryPoint
class CustomizationActivity : ComponentActivity() {

    private val viewModel: CustomizationViewModel by viewModels()
    private var phonePermissionGranted by mutableStateOf(false)
    private var phonePermissionDenied by mutableStateOf(false)
    private val phonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        phonePermissionGranted = granted
        phonePermissionDenied = !granted
        if (granted) viewModel.setIgnorePhoneInterruption(false)
    }

    private val backgroundFilePicker = registerForActivityResult(object : ActivityResultContracts.OpenDocument() {
        override fun createIntent(context: android.content.Context, input: Array<String>): Intent =
            super.createIntent(context, input).apply {
                flags = (flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION.inv()) or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            }
    }) { uri -> if (uri != null) viewModel.selectBackgroundSource(com.azavern.aviplayer.data.model.BackgroundSourceKind.FILE, uri) }

    private val backgroundFolderPicker = registerForActivityResult(object : ActivityResultContracts.OpenDocumentTree() {
        override fun createIntent(context: android.content.Context, input: android.net.Uri?): Intent =
            super.createIntent(context, input).apply {
                flags = (flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION.inv()) or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            }
    }) { uri -> if (uri != null) viewModel.selectBackgroundSource(com.azavern.aviplayer.data.model.BackgroundSourceKind.FOLDER, uri) }

    private fun openBackgroundFile() {
        try { backgroundFilePicker.launch(arrayOf("audio/*")) }
        catch (_: android.content.ActivityNotFoundException) { viewModel.onBackgroundPickerUnavailable() }
        catch (_: SecurityException) { viewModel.onBackgroundPickerUnavailable() }
    }

    private fun openBackgroundFolder() {
        try { backgroundFolderPicker.launch(null) }
        catch (_: android.content.ActivityNotFoundException) { viewModel.onBackgroundPickerUnavailable() }
        catch (_: SecurityException) { viewModel.onBackgroundPickerUnavailable() }
    }

    private fun setIgnorePhone(ignore: Boolean) {
        if (ignore || phonePermissionGranted) viewModel.setIgnorePhoneInterruption(ignore)
        else phonePermission.launch(Manifest.permission.READ_PHONE_STATE)
    }

    override fun onResume() {
        super.onResume()
        phonePermissionGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        if (phonePermissionGranted) phonePermissionDenied = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            AppTheme(themeConfig = uiState.themeConfig) {
                CustomizationScreen(
                    viewModel = viewModel,
                    onBackClick = { finish() },
                    onChooseBackgroundFile = ::openBackgroundFile,
                    onChooseBackgroundFolder = ::openBackgroundFolder,
                    phonePermissionGranted = phonePermissionGranted,
                    phonePermissionDenied = phonePermissionDenied,
                    onIgnorePhoneChanged = ::setIgnorePhone,
                    onRequestPhonePermission = { phonePermission.launch(Manifest.permission.READ_PHONE_STATE) },
                    onOpenPhonePermissionSettings = {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
                    }
                )
            }
        }
    }
}
