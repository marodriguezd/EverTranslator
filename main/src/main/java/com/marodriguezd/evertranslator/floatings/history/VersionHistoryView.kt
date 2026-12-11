package com.marodriguezd.evertranslator.floatings.history

import android.content.Context
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.databinding.ViewVersionHistoryBinding
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.Utils
import com.marodriguezd.evertranslator.utils.getThemedLayoutInflater
import com.marodriguezd.evertranslator.utils.setAutoDarkMode

class VersionHistoryView(context: Context) : DialogView(context) {
    private val viewModel: VersionHistoryViewModel by lazy { VersionHistoryViewModel(viewScope) }

    private val binding = ViewVersionHistoryBinding.inflate(context.getThemedLayoutInflater())

    private val logger: Logger by lazy { Logger(this::class) }

    init {
        setTitle(context.getString(R.string.title_version_history))
        setDialogType(DialogType.CONFIRM_CANCEL)
        setButtonOkText(context.getString(R.string.text_open_in_browser))
        setButtonCancelText(context.getString(R.string.text_close))
        onButtonOkClicked = {
            viewModel.versionHistoryUrl.value?.also { url ->
                Utils.openBrowser(url)
            }
        }
        setContentView(binding.root)
    }

    override fun onAttachedToScreen() {
        super.onAttachedToScreen()
        binding.root.setAutoDarkMode()

        viewModel.versionHistoryUrl.observe(lifecycleOwner) {
            binding.root.loadUrl(it)
        }

        viewModel.load()
    }
}
