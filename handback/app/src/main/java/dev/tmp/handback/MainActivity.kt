package dev.tmp.handback

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import dev.tmp.handback.ui.HandbackRoot

/** Single activity. AppCompat is used for per-app language on every supported Android version. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val graph = (application as HandbackApp).graph
        setContent { HandbackRoot(graph) }
    }
}
