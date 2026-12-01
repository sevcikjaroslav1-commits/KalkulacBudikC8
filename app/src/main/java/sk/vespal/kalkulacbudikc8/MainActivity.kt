package sk.vespal.kalkulacbudikc8

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import sk.vespal.kalkulacbudikc8.alarm.AlarmScheduler
import sk.vespal.kalkulacbudikc8.alarm.AlarmStore
import sk.vespal.kalkulacbudikc8.ui.AppRoot
import sk.vespal.kalkulacbudikc8.ui.KbTheme
import sk.vespal.kalkulacbudikc8.ui.Tab

/** Zvýši sa pri každom návrate do aplikácie – obrazovky podľa toho znova skontrolujú povolenia. */
object Resume {
    var tick by mutableIntStateOf(0)
}

class MainActivity : ComponentActivity() {

    private var requestedTab by mutableStateOf<Tab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        Lang.init(this)
        AlarmStore.load(this)
        // Istota: po aktualizácii aplikácie alebo zmene povolení sú budíky vždy naplánované.
        AlarmScheduler.scheduleAll(this)
        requestedTab = tabFrom(intent)
        setContent {
            KbTheme {
                AppRoot(requestedTab = requestedTab, onTabConsumed = { requestedTab = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tabFrom(intent)?.let { requestedTab = it }
    }

    override fun onResume() {
        super.onResume()
        Resume.tick++
    }

    private fun tabFrom(intent: Intent?): Tab? =
        if (intent?.getStringExtra(EXTRA_TAB) == "alarm") Tab.ALARM else null

    companion object {
        const val EXTRA_TAB = "tab"
    }
}
