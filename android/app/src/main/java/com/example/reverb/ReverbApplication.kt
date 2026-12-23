package com.example.reverb

import android.app.Application
import dev.zacsweers.metro.createGraphFactory

class ReverbApplication : Application() {
    val graph: AppGraph by lazy {
        createGraphFactory<AppGraph.Factory>().create(this)
    }
}