package com.kaushalvasava.apps.documind

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kaushalvasava.apps.documind.ui.screen.DetailScreen
import com.kaushalvasava.apps.documind.ui.screen.MainScreen
import com.kaushalvasava.apps.documind.ui.screen.PdfViewerScreen
import com.kaushalvasava.apps.documind.ui.screen.SearchScreen
import com.kaushalvasava.apps.documind.ui.screen.SettingsScreen
import com.kaushalvasava.apps.documind.ui.theme.DocumentScannerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // State to hold the PDF Uri
    private var pdfUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Check the intent when the app is first created
        handleIntent(intent)

        setContent {
            val prefs = remember { getSharedPreferences("app_settings", Context.MODE_PRIVATE) }
            var isDynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", false)) }

            DocumentScannerTheme(dynamicColor = isDynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (pdfUri.value != null) {
                        PdfViewerScreen(pdfUri = pdfUri.value!!, onNavigateBack = {
                            finish()
                        })
                    } else {
                        DocuMindAppNavigation(
                            isDynamicColor = isDynamicColor,
                            onDynamicColorToggle = { enabled ->
                                isDynamicColor = enabled
                                prefs.edit().putBoolean("dynamic_color", enabled).apply()
                            }
                        )
                    }
                }
            }
        }
    }

    // Handle new intents if the app is already open in the background (because of singleTop)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW && intent.type == "application/pdf") {
            // Extract the URI from the intent data
            pdfUri.value = intent.data
        }
    }
}

@Composable
fun DocuMindAppNavigation(
    isDynamicColor: Boolean = false,
    onDynamicColorToggle: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main"
    ) {
        composable("main") {
            MainScreen(
                onNavigateToDetail = { docId ->
                    navController.navigate("detail/$docId")
                },
                onNavigateToSearch = {
                    navController.navigate("search")
                },
                isDynamicColor = isDynamicColor,
                onDynamicColorToggle = onDynamicColorToggle
            )
        }
        composable("search") {
            SearchScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToDetail = { docId ->
                    navController.navigate("detail/$docId")
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                isDynamicColor = isDynamicColor,
                onDynamicColorToggle = onDynamicColorToggle
            )
        }
        composable(
            route = "detail/{docId}",
            arguments = listOf(navArgument("docId") { type = NavType.StringType })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getString("docId") ?: ""
            DetailScreen(
                docId = docId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToPdfViewer = { pdfUri ->
                    val encodedUri = Uri.encode(pdfUri)
                    navController.navigate("pdf_viewer/$encodedUri")
                }
            )
        }
        composable(
            route = "pdf_viewer/{pdfUri}",
            arguments = listOf(navArgument("pdfUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val encodedUri = backStackEntry.arguments?.getString("pdfUri") ?: ""
            val pdfUriStr = Uri.decode(encodedUri)
            PdfViewerScreen(
                pdfUri = Uri.parse(pdfUriStr),
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
