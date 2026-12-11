package com.marodriguezd.evertranslator.floatings.readme

import android.content.Context
import android.view.View
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.dialog.DialogView

class ReadmeView(context: Context) :
    DialogView(context) {

    companion object {
        var VERSION = "2.2.0"
    }

    init {
        setTitle(context.getString(R.string.title_guide))
        setDialogType(DialogType.CONFIRM_ONLY)
        setCancelByClickingOutside(true)
        setContentView(View.inflate(context, R.layout.view_help, null))
    }
}
