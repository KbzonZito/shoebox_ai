package dev.martinvergara.shoebox.ai

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Store.get(this)
        if (BuildConfig.TESTABLE) intent.getStringExtra("server")?.let { store.testServer = it }
        // The key and the text of screenshots don't belong in the recent apps' picture
        else window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val state by store.state.collectAsState()
            AiTheme(state) { App(store, state) }
        }
    }

    override fun onResume() {
        super.onResume()
        // A new month, or what was spent while away
        Store.get(this).refresh()
    }
}
