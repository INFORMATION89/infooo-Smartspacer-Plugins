package com.kieronquinn.app.smartspacer.plugin.uber.ui.activities

import android.os.Bundle
import android.content.Intent
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.annotation.NavigationRes
import androidx.fragment.app.FragmentActivity
import com.kieronquinn.app.smartspacer.plugin.shared.repositories.NavGraphRepository
import com.kieronquinn.app.smartspacer.plugin.uber.R
import com.kieronquinn.app.smartspacer.plugin.uber.ui.screens.configuration.ConfigurationFragment

class ConfigurationActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(FrameLayout(this).apply { id = R.id.uber_configuration_host })
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.uber_configuration_host, ConfigurationFragment())
                .commit()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        (supportFragmentManager.findFragmentById(R.id.uber_configuration_host) as? ConfigurationFragment)
            ?.configure(intent)
    }

    enum class NavGraphMapping(
        override val className: String,
        @NavigationRes override val graph: Int
    ) : NavGraphRepository.NavGraphMapping {
        TARGET_UBER(".ui.activities.UberConfigurationActivity", R.navigation.nav_graph_configuration)
    }
}
