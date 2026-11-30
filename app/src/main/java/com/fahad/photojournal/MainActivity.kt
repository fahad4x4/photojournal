package com.fahad.photojournal

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fahad.photojournal.ui.PhotoJournalApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhotoJournalApp()
        }
        // بعض الأجهزة ترسم شريط تمرير النظام فوق الواجهة؛ نعطّله ليبقى التمرير كما في iOS.
        window.decorView.post { disablePlatformScrollbars(window.decorView) }
    }

    private fun disablePlatformScrollbars(view: View) {
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                disablePlatformScrollbars(view.getChildAt(index))
            }
        }
    }
}
