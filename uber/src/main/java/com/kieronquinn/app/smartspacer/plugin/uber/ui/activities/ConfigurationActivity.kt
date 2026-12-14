package com.kieronquinn.app.smartspacer.plugin.uber.ui.activities

import android.content.Intent
import androidx.annotation.NavigationRes
import com.kieronquinn.app.smartspacer.plugin.shared.repositories.NavGraphRepository
import com.kieronquinn.app.smartspacer.plugin.shared.ui.activities.BaseConfigurationActivity
import com.kieronquinn.app.smartspacer.plugin.uber.R

class ConfigurationActivity: BaseConfigurationActivity() {

    //The activity is singleInstance, so opening another Target instance's settings lands here
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    //Mapping of activity-aliases to their respective Nav Graph resources
    enum class NavGraphMapping(
        override val className: String,
        @NavigationRes override val graph: Int
    ): NavGraphRepository.NavGraphMapping {
        TARGET_UBER(
            ".ui.activities.UberConfigurationActivity",
            R.navigation.nav_graph_configuration
        )
    }

}