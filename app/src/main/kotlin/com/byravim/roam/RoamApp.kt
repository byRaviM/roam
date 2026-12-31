package com.byravim.roam

import android.app.Application
import com.byravim.roam.data.Store
import com.byravim.roam.widget.CountdownWidget

class RoamApp : Application() {
    lateinit var store: Store
        private set

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        store.onChange = { CountdownWidget.refresh(this) }
    }
}
