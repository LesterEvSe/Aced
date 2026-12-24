package app.aced

import android.app.Application

class AcedApp : Application() {
    val parts: AppParts by lazy { AppParts(this) }
}
