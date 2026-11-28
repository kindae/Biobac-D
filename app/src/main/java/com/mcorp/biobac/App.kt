package com.mcorp.biobac

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.mcorp.biobac.ads.Ads
import com.mcorp.biobac.data.Content
import com.mcorp.biobac.data.Prefs

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Content.init(this)
        AppCompatDelegate.setDefaultNightMode(Prefs.nightMode)
        Ads.register(this)
    }
}
