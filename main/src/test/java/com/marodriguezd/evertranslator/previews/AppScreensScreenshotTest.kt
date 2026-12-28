package com.marodriguezd.evertranslator.previews

import android.content.Context
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.CheckedTextView
import android.widget.ImageView
import android.widget.RadioButton
import androidx.appcompat.app.AppCompatActivity
import com.chibatching.kotpref.Kotpref
import com.github.takahirom.roborazzi.captureRoboImage
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.pages.launch.LaunchActivity
import com.marodriguezd.evertranslator.pages.setting.SettingActivity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every screen of the app as a golden render of the real code — the
 * project's preview infrastructure under the fleet standard that
 * prototypes are renders of the code, never mock images, with full
 * coverage, so every screen can be reviewed without building the app.
 * The catalogue is the 20 layouts in `res/layout`, each rendered once;
 * the settings entry renders the real [SettingActivity], whose fragment
 * hosts the preference screen, so that screen is covered by the same
 * golden. EverTranslator is a Views/XML app, so the Compose route does
 * not apply: Robolectric's native graphics mode renders the production
 * layouts and views on the JVM, in night mode (the Verdigrís reference
 * render is the dark one) and the default locale, at a Pixel 5-class
 * size and density. The render SDK is 35, not the project's compileSdk
 * 34: Robolectric's API 34 android-all build is internally inconsistent
 * (its VirtualDeviceManager references a listener class the same build
 * does not ship, so any activity creation dies), and 35 is also the
 * framework the maintainer's device runs.
 *
 * Renders are hosted in a real activity, because that is the only
 * context the screens ever run in: AppCompat widgets resolve the app
 * theme there, `FragmentContainerView` layouts need a fragment host, and
 * the two activity screens are rendered by running their real activities
 * (their fragments included). The floating layouts are hosted the same
 * way for uniformity; in production they live in overlay windows with
 * the same theme.
 *
 * Two leaf widgets cannot exist on a JVM and are substituted at
 * inflation time, in [renderSubstituting] only: `GifImageView` (its
 * native library cannot load off-device; an `ImageView` takes its
 * place, without the animation) and `WebView` (Robolectric has no
 * rendering surface for it; an empty `View` takes its place). Layout,
 * theme and every other widget in those screens are the production ones.
 *
 * The golden images live in `src/test/snapshots` and are verified by the
 * unit-test gate of the gauntlet. After an intentional visual change,
 * re-record them with `./gradlew :main:recordRoborazziDevDebug` and
 * review the diff like any other change. A new screen joins the catalogue
 * by adding its render here in the same change that adds the screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w411dp-h891dp-port-night-xxhdpi")
class AppScreensScreenshotTest {

    @Before
    fun setUp() {
        // On device, kotpref's own init provider runs before the app;
        // Robolectric does not run it, so the test restores that
        // precondition for the screens that read preferences.
        Kotpref.init(RuntimeEnvironment.getApplication())
    }

    private fun hostActivity(): AppCompatActivity {
        val controller = Robolectric.buildActivity(AppCompatActivity::class.java)
        val activity = controller.get()
        activity.setTheme(R.style.Theme_EverTranslator)
        controller.create().start().resume().visible()
        return activity
    }

    private fun render(layoutRes: Int, bind: (View) -> Unit = {}): View {
        val activity = hostActivity()
        val view = LayoutInflater.from(activity).inflate(layoutRes, null, false)
        bind(view)
        activity.setContentView(view)
        return view
    }

    private fun renderSubstituting(layoutRes: Int): View {
        val activity = hostActivity()
        val themed = ContextThemeWrapper(activity, R.style.Theme_EverTranslator)
        val inflater = LayoutInflater.from(themed).cloneInContext(themed)
        inflater.factory2 = object : LayoutInflater.Factory2 {
            override fun onCreateView(
                parent: View?,
                name: String,
                context: Context,
                attrs: AttributeSet
            ): View? = when (name) {
                "pl.droidsonroids.gif.GifImageView" -> ImageView(context, attrs)
                "WebView" -> View(context, attrs)
                else -> null
            }

            override fun onCreateView(name: String, context: Context, attrs: AttributeSet): View? =
                onCreateView(null, name, context, attrs)
        }
        val view = inflater.inflate(layoutRes, null, false)
        activity.setContentView(view)
        return view
    }

    private fun contentOf(activity: AppCompatActivity): View =
        activity.findViewById(android.R.id.content)

    @Test
    fun activityLaunch() {
        val activity = Robolectric.buildActivity(LaunchActivity::class.java).setup().get()
        contentOf(activity).captureRoboImage()
    }

    @Test
    fun activitySetting() {
        val activity = Robolectric.buildActivity(SettingActivity::class.java).setup().get()
        contentOf(activity).captureRoboImage()
    }

    @Test
    fun floatingMainBar() {
        render(R.layout.floating_main_bar).captureRoboImage()
    }

    @Test
    fun floatingMenu() {
        render(R.layout.floating_menu).captureRoboImage()
    }

    @Test
    fun floatingDialog() {
        render(R.layout.floating_dialog).captureRoboImage()
    }

    @Test
    fun floatingResultView() {
        render(R.layout.floating_result_view).captureRoboImage()
    }

    @Test
    fun resultPanel() {
        render(R.layout.view_result_panel).captureRoboImage()
    }

    @Test
    fun floatingTranslationSelectPanel() {
        render(R.layout.floating_translation_select_panel).captureRoboImage()
    }

    @Test
    fun floatingTextInfoSearch() {
        render(R.layout.floating_text_info_search).captureRoboImage()
    }

    @Test
    fun floatingScreenCircling() {
        render(R.layout.floating_screen_circling).captureRoboImage()
    }

    @Test
    fun permissionCaptureScreen() {
        render(R.layout.permission_capture_screen_fragment).captureRoboImage()
    }

    @Test
    fun permissionFloatWindow() {
        render(R.layout.permission_float_window_fragment).captureRoboImage()
    }

    @Test
    fun fontSizeAdjuster() {
        render(R.layout.view_font_size_adjuster).captureRoboImage()
    }

    @Test
    fun help() {
        renderSubstituting(R.layout.view_help).captureRoboImage()
    }

    @Test
    fun recognizedTextEditor() {
        render(R.layout.view_recognized_text_editor).captureRoboImage()
    }

    @Test
    fun versionHistory() {
        renderSubstituting(R.layout.view_version_history).captureRoboImage()
    }

    @Test
    fun licenses() {
        render(R.layout.view_licenses).captureRoboImage()
    }

    // The three list-item layouts carry their content only as
    // design-time `tools:` attributes; adapters set the real text when
    // binding. The renders set the same sample values the layout editor
    // shows, or the rows would render empty.
    @Test
    fun langListItem() {
        render(R.layout.item_lang_list) { view ->
            (view as CheckedTextView).text = "English"
        }.captureRoboImage()
    }

    @Test
    fun menuItem() {
        render(R.layout.item_menu) { view ->
            (view as Button).text = "Selection"
        }.captureRoboImage()
    }

    @Test
    fun menuCheckableItem() {
        render(R.layout.item_menu_checkable) { view ->
            (view as RadioButton).apply {
                text = "Selection"
                isChecked = true
            }
        }.captureRoboImage()
    }
}
