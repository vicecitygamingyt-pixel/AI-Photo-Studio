package com.example

import android.app.Application
import com.example.firebase.FirebaseManager

class AiPhotoStudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseManager.initialize(this)
    }
}
