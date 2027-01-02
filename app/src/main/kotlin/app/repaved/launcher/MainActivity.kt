package app.repaved.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * The one screen of 0.1. It is a plain app for now. It becomes the home
 * screen in 0.3.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The app draws under the system bars, from edge to edge.
        enableEdgeToEdge()

        // The map goes here.
        setContent {}
    }
}
