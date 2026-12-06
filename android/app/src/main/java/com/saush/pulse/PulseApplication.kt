package com.saush.pulse

import android.app.Application
import com.saush.pulse.data.AppContainer

class PulseApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

