package com.aajli.pdfreader

import android.app.Application
import com.aajli.pdfreader.core.FeatureGuard
import java.io.File

class PdfReaderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FeatureGuard.init(this)
        // v1.3.0 auto-saved drawings next to the original; v1.3.1 never does. Remove those leftovers.
        runCatching { File(filesDir, "annotations").deleteRecursively() }
    }
}
