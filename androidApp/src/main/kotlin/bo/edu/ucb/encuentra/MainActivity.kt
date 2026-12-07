package bo.edu.ucb.encuentra

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import bo.edu.ucb.encuentra.navigation.ExternalUriHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Íconos claros en la barra de estado: todas las pantallas del Figma tienen el header azul arriba.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        
        Log.d("CONFIG_TEST", "BASE_URL: ${BuildConfig.BASE_URL}")
        Log.d("CONFIG_TEST", "APP_NAME: ${BuildConfig.APP_NAME}")

        setContent {
            App()
        }
        // N02: al tocar un push que mostró el sistema (app en segundo plano), el deep link viene en el dato "link".
        pushLink(intent)?.let(ExternalUriHandler::onNewUri)
    }

    // Deep link (ucbencuentra://match/...) con la app ya abierta: se lo pasamos a la navegación.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        (intent.data?.toString() ?: pushLink(intent))?.let(ExternalUriHandler::onNewUri)
    }

    private fun pushLink(intent: Intent?): String? =
        intent?.getStringExtra("link")?.takeIf { it.startsWith("ucbencuentra://") }

}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}