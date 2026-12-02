package com.example.naturequesthomescreen

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.naturequesthomescreen.ui.theme.NatureQuestHomeScreenTheme
import com.example.notification.NotificationService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class MainActivity : ComponentActivity() {
    companion object {
        // Configure the shared instance once, including across activity recreation.
        private val configureFirestore: Unit by lazy {
            FirebaseFirestore.getInstance().firestoreSettings =
                FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureFirestore

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        FirebaseAuth.getInstance().currentUser?.let { user ->
            FirebaseCrashlytics.getInstance().setUserId(user.uid)
            try {
                startService(Intent(this, NotificationService::class.java))
            } catch (_: Exception) { }
        }

        setContent {
            NatureQuestHomeScreenTheme {
                NavigateToScreen(
                    onMapClick = {
                        startActivity(Intent(this@MainActivity, MapActivity::class.java))
                    },
                    onUploadClick = {
                        startActivity(Intent(this@MainActivity, PhotoUploadActivity::class.java))
                    }
                )
            }
        }
    }
}
