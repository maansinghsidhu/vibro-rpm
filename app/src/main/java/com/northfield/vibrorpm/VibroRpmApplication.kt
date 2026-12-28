package com.northfield.vibrorpm

import android.app.Application
import com.google.firebase.FirebaseApp

class VibroRpmApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
    }
}
