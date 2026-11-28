package com.kindae.biobacd

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Prefs

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Content.init(this)
        AppCompatDelegate.setDefaultNightMode(Prefs.nightMode)
    }
}
