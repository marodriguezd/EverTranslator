package com.marodriguezd.evertranslator.floatings.main

import android.content.Context
import android.graphics.Point
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.databinding.FloatingMainBarBinding
import com.marodriguezd.evertranslator.floatings.base.MovableFloatingView
import com.marodriguezd.evertranslator.floatings.history.VersionHistoryView
import com.marodriguezd.evertranslator.floatings.licenses.LicensesView
import com.marodriguezd.evertranslator.floatings.manager.FloatingStateManager
import com.marodriguezd.evertranslator.floatings.manager.State
import com.marodriguezd.evertranslator.floatings.menu.MenuView
import com.marodriguezd.evertranslator.floatings.readme.ReadmeView
import com.marodriguezd.evertranslator.floatings.translationSelectPanel.TranslationSelectPanel
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.pages.setting.SettingActivity
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.utils.*

class MainBar(context: Context) : MovableFloatingView(context) {
    override val layoutId: Int
        get() = R.layout.floating_main_bar

    override val initialPosition: Point
        get() =
            if (SettingManager.restoreMainBarPosition) AppPref.lastMainBarPosition
            else Point(0, 0)

    override val enableDeviceDirectionTracker: Boolean
        get() = true

    override val moveToEdgeAfterMoved: Boolean
        get() = true

    override val fadeOutAfterMoved: Boolean
        get() = !arrayOf(State.ScreenCircling, State.ScreenCircled)
            .contains(FloatingStateManager.currentState)
                && !menuView.attached
                && SettingManager.enableFadingOutWhileIdle
    override val fadeOutDelay: Long
        get() = SettingManager.timeoutToFadeOut
    override val fadeOutDestinationAlpha: Float
        get() = SettingManager.opaquePercentageToFadeOut

    private val binding: FloatingMainBarBinding = FloatingMainBarBinding.bind(rootLayout)

    private val menuView: MenuView by lazy {
        MenuView(context, false).apply {
            setAnchor(binding.btMenu)

            onAttached = { rescheduleFadeOut() }
            onDetached = { rescheduleFadeOut() }
            onItemSelected = { view, key ->
                view.detachFromScreen()
                viewModel.onMenuItemClicked(key)
                rescheduleFadeOut()
            }
        }
    }

    private val viewModel: MainBarViewModel by lazy { MainBarViewModel(viewScope) }

    init {
        binding.setViews()
        applyGlass(binding.card)
        setDragView(binding.btMenu)
    }

    private fun FloatingMainBarBinding.setViews() {
        btLangSelector.clickOnce {
            rescheduleFadeOut()
            TranslationSelectPanel(context).attachToScreen()
        }

        btSelect.clickOnce {
            FloatingStateManager.startScreenCircling()
        }

        btTranslate.clickOnce {
            EventLog.logClickTranslationStartButton()
            FloatingStateManager.startScreenCapturing(viewModel.selectedOCRLang)
        }

        btClose.clickOnce {
            FloatingStateManager.cancelScreenCircling()
        }

        btMenu.clickOnce {
            viewModel.onMenuButtonClicked()
        }

        viewModel.languageText.observe(lifecycleOwner) {
            btLangSelector.text = it
            moveToEdgeIfEnabled()
        }

        viewModel.displayTranslatorIcon.observe(lifecycleOwner) {
            if (it == null) {
                ivGoogleTranslator.setImageDrawable(null)
                ivGoogleTranslator.hide()
            } else {
                ivGoogleTranslator.setImageResource(it)
                ivGoogleTranslator.show()
            }
            moveToEdgeIfEnabled()
        }

        viewModel.displaySelectButton.observe(lifecycleOwner) {
            btSelect.showOrHide(it)
            moveToEdgeIfEnabled()
        }

        viewModel.displayTranslateButton.observe(lifecycleOwner) {
            btTranslate.showOrHide(it)
            moveToEdgeIfEnabled()
        }

        viewModel.displayCloseButton.observe(lifecycleOwner) {
            btClose.showOrHide(it)
            moveToEdgeIfEnabled()
        }

        viewModel.displayMenuItems.observe(lifecycleOwner) {
            with(menuView) {
                updateData(it)
                attachToScreen()
            }
        }

        viewModel.rescheduleFadeOut.observe(lifecycleOwner) {
            rescheduleFadeOut()
        }

        viewModel.showSettingPage.observe(lifecycleOwner) {
            SettingActivity.start(context)
        }

        viewModel.openBrowser.observe(lifecycleOwner) {
            Utils.openBrowser(it)
        }

        viewModel.showVersionHistory.observe(lifecycleOwner) {
            VersionHistoryView(context).attachToScreen()
        }

        viewModel.showReadme.observe(lifecycleOwner) {
            ReadmeView(context).attachToScreen()
        }

        viewModel.showLicenses.observe(lifecycleOwner) {
            LicensesView(context).attachToScreen()
        }
    }

    override fun onAttachedToScreen() {
        super.onAttachedToScreen()
        viewModel.onAttachedToScreen()
    }

    override fun onDetachedFromScreen() {
        super.onDetachedFromScreen()
        viewModel.saveLastPosition(params.x, params.y)
    }
}
