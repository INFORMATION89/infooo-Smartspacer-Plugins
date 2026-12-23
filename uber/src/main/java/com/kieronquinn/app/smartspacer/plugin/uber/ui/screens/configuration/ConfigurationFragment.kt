package com.kieronquinn.app.smartspacer.plugin.uber.ui.screens.configuration

import android.os.Bundle
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.kieronquinn.app.smartspacer.plugin.shared.ui.base.BackAvailable
import com.kieronquinn.app.smartspacer.plugin.uber.ui.screens.configuration.ConfigurationViewModel.State
import com.kieronquinn.app.smartspacer.sdk.SmartspacerConstants.EXTRA_SMARTSPACER_ID
import org.koin.androidx.viewmodel.ext.android.viewModel

class ConfigurationFragment : Fragment(), BackAvailable {
    private val viewModel by viewModel<ConfigurationViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configure(requireActivity().intent)
    }

    internal fun configure(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_SMARTSPACER_ID)
        if (id == null) requireActivity().finish() else viewModel.setup(id)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by viewModel.state.collectAsState()
                val preview by viewModel.previewData.collectAsState()
                SettingsTheme {
                    UberSettingsScreen(
                        settings = (state as? State.Loaded)?.targetData,
                        preview = preview,
                        onDynamicChanged = viewModel::onShowExpandedInfoChanged,
                        onHideChanged = viewModel::onHideNotificationChanged,
                        onPercentageChanged = viewModel::onShowPercentageChanged
                    )
                }
            }
        }
}
