package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.notifications.PickupReminderScheduler
import com.example.ui.VantBarApp
import com.example.ui.VantBarViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: VantBarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure edge-to-edge with light icons over the signature #17211D dark-green header
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        PickupReminderScheduler.ensureChannel(this)

        val initialOrderId = intent?.getLongExtra(PickupReminderScheduler.EXTRA_ORDER_ID, 0L)
            ?.takeIf { it > 0L }

        setContent {
            VantBarApp(
                viewModel = viewModel,
                initialOrderIdFromNotification = initialOrderId
            )
        }
    }
}
