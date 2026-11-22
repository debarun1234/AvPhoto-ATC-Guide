package dev.debarun.blrspotter

import android.app.Application
import dev.debarun.blrspotter.data.Net
import org.osmdroid.config.Configuration
import java.io.File

class SpotterApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val c = Configuration.getInstance()
        c.userAgentValue = Net.UA
        val base = File(filesDir, "osmdroid").apply { mkdirs() }
        c.osmdroidBasePath = base
        c.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
        c.tileFileSystemCacheMaxBytes = 200L * 1024 * 1024
        c.tileFileSystemCacheTrimBytes = 160L * 1024 * 1024
    }
}
