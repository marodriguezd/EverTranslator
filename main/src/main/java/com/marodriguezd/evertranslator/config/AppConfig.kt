package com.marodriguezd.evertranslator.config

import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.utils.Utils

/**
 * Static, bundled configuration.
 *
 * This replaces Firebase Remote Config: every value ships inside the APK,
 * so the app makes no configuration/telemetry request to Firebase at all.
 * The defaults are the ones that used to live in
 * `res/xml/remote_config_defaults.xml`.
 */
object AppConfig {

    /** Group identifier kept for local logging of Azure quota errors. */
    val microsoftTranslationKeyGroupId: String = "local"

    /**
     * Microsoft Azure Translator subscription key, taken from the bundled
     * string resource (empty by default). Provide a key at build time in
     * `res/values/keys.xml` to enable the Azure provider; the on-device
     * ML Kit provider needs no key.
     */
    val microsoftTranslationKey: String
        get() = Utils.context.getString(R.string.microsoftSubscriptionKey)

    val privacyPolicyUrl: String =
        "https://sites.google.com/view/privacy-policy-evertranslator"

    val aboutUrl: String =
        "https://github.com/marodriguezd/EverTranslator"
}
