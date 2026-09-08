package com.kaushalvasava.apps.documind

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DocuMindApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }

//    private fun initFallback() {
//        try {
//            val options = FirebaseOptions.Builder()
//                .setApplicationId("1:100000000000:android:documind")
//                .setApiKey("AIzaSyDocuMindFallbackKey123456789")
//                .setProjectId("documind-app")
//                .build()
//            FirebaseApp.initializeApp(this, options)
//        } catch (ex: Exception) {
//            Log.e("DocuMindApp", "Failed fallback Firebase init: ${ex.message}")
//        }
//    }
}
