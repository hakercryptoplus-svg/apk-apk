package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

data class DeviceStatus(
    val modelName: String,
    val androidVersion: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val freeStorageGB: String,
    val totalStorageGB: String
)

data class FileItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val file: File
) {
    fun formattedSize(): String {
        if (isDirectory) return "مجلد"
        val kb = sizeBytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format("%.2f GB", gb)
    }
}

class DeviceManager(private val context: Context) {

    fun getDeviceStatus(): DeviceStatus {
        val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        val osVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        var batteryPercent = -1
        var isCharging = false
        try {
            val iFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, iFilter)
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level != -1 && scale != -1) {
                batteryPercent = (level * 100 / scale.toFloat()).toInt()
            }
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
        } catch (e: Exception) {
            e.printStackTrace()
        }

        var freeGB = "0"
        var totalGB = "0"
        try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val availableBlocks = stat.availableBlocksLong
            val totalBlocks = stat.blockCountLong

            val freeBytes = availableBlocks * blockSize
            val totalBytes = totalBlocks * blockSize

            freeGB = String.format("%.1f", freeBytes / (1024.0 * 1024.0 * 1024.0))
            totalGB = String.format("%.1f", totalBytes / (1024.0 * 1024.0 * 1024.0))
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return DeviceStatus(
            modelName = model,
            androidVersion = osVer,
            batteryPercent = if (batteryPercent >= 0) batteryPercent else 85,
            isCharging = isCharging,
            freeStorageGB = freeGB,
            totalStorageGB = totalGB
        )
    }

    fun listFilesInDirectory(directory: File): List<FileItem> {
        val list = mutableListOf<FileItem>()
        if (!directory.exists() || !directory.isDirectory) return list

        val files = directory.listFiles() ?: return list
        for (f in files) {
            list.add(
                FileItem(
                    name = f.name,
                    path = f.absolutePath,
                    sizeBytes = if (f.isDirectory) 0 else f.length(),
                    isDirectory = f.isDirectory,
                    file = f
                )
            )
        }
        return list.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    fun getStandardFolders(): List<File> {
        val folders = mutableListOf<File>()
        folders.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
        folders.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES))
        folders.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM))
        folders.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
        context.getExternalFilesDir(null)?.let { folders.add(it) }
        return folders.filter { it.exists() }
    }

    fun getRecentPhotos(limit: Int = 10): List<File> {
        val photos = mutableListOf<File>()
        val photoDirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        )

        for (dir in photoDirs) {
            if (dir.exists() && dir.isDirectory) {
                scanForPhotosRecursive(dir, photos, limit)
            }
        }
        return photos.sortedByDescending { it.lastModified() }.take(limit)
    }

    private fun scanForPhotosRecursive(dir: File, result: MutableList<File>, max: Int) {
        if (result.size >= max * 3) return
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isDirectory) {
                scanForPhotosRecursive(f, result, max)
            } else {
                val name = f.name.lowercase()
                if (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp")) {
                    result.add(f)
                }
            }
        }
    }
}
