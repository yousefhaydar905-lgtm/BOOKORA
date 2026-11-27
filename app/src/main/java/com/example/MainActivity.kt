package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.BookoraDatabase
import com.example.data.local.UserPreferences
import com.example.data.repository.BookoraRepository
import com.example.ui.navigation.BookoraAppHost
import com.example.ui.theme.BookoraTheme
import com.example.ui.viewmodel.BookoraViewModel
import com.example.util.PdfFileManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = BookoraDatabase.getInstance(applicationContext)
        val userPrefs = UserPreferences(applicationContext)
        val pdfManager = PdfFileManager(applicationContext)
        val repository = BookoraRepository(
            dao = database.bookoraDao(),
            prefs = userPrefs,
            pdfManager = pdfManager
        )
        val factory = BookoraViewModel.Factory(repository)

        setContent {
            val viewModel: BookoraViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BookoraTheme(darkTheme = uiState.settings.useDarkAppTheme) {
                BookoraAppHost(viewModel = viewModel)
            }
        }
    }
}
