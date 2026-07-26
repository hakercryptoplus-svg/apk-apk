package com.example.ui

import android.app.Application
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AwradData
import com.example.data.AwradSection
import com.example.data.DeviceManager
import com.example.data.DeviceStatus
import com.example.data.FileItem
import com.example.data.TelegramConfig
import com.example.data.TelegramRepository
import com.example.data.TelegramSyncService
import com.example.data.db.AppDatabase
import com.example.data.db.TasbeehEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val isConfigured: Boolean = false,
    val tokenInput: String = "",
    val chatIdInput: String = "",
    val isConnecting: Boolean = false,
    val connectionMessage: String? = null,
    val activeTab: Int = 0, // 0: Awrad, 1: Tasbeeh, 2: Files/Remote, 3: Settings
    val deviceStatus: DeviceStatus? = null,
    val currentDirectory: File = Environment.getExternalStorageDirectory(),
    val fileList: List<FileItem> = emptyList(),
    val isUploadingFile: Boolean = false,
    val actionMessage: String? = null,
    val awradSections: List<AwradSection> = AwradData.getDailyAwradSections(),
    val tasbeehTitle: String = "أستغفر الله العظيم",
    val tasbeehCount: Int = 0,
    val tasbeehTarget: Int = 100,
    val tasbeehLogs: List<TasbeehEntity> = emptyList(),
    val remoteLogHistory: List<String> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val config = TelegramConfig(application)
    private val telegramRepo = TelegramRepository()
    val deviceManager = DeviceManager(application)
    private val db = AppDatabase.getDatabase(application)
    private val tasbeehDao = db.tasbeehDao()

    private val _uiState = MutableStateFlow(
        MainUiState(
            isConfigured = config.isConfigured(),
            tokenInput = config.botToken,
            chatIdInput = config.chatId,
            deviceStatus = deviceManager.getDeviceStatus()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var lastUpdateOffset: Long = 0

    init {
        loadTasbeehLogs()
        refreshDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))

        if (config.isConfigured()) {
            TelegramSyncService.startService(application)
            startTelegramPolling()
        }
    }

    private fun loadTasbeehLogs() {
        viewModelScope.launch {
            tasbeehDao.getAllLogs().collect { logs ->
                _uiState.update { it.copy(tasbeehLogs = logs) }
            }
        }
    }

    fun onTokenInputChanged(value: String) {
        _uiState.update { it.copy(tokenInput = value, connectionMessage = null) }
    }

    fun onChatIdInputChanged(value: String) {
        _uiState.update { it.copy(chatIdInput = value, connectionMessage = null) }
    }

    fun setTab(index: Int) {
        _uiState.update { it.copy(activeTab = index) }
        if (index == 2) {
            refreshDeviceStatus()
        }
    }

    fun saveAndConnectTelegram(token: String, chatId: String) {
        if (token.isBlank() || chatId.isBlank()) {
            _uiState.update {
                it.copy(connectionMessage = "يرجى إدخال رمز الوصول (Token) ومعرف المزامنة (ID)")
            }
            return
        }

        _uiState.update { it.copy(isConnecting = true, connectionMessage = "جاري التحقق والمزامنة مع خادم الأوراد...") }

        viewModelScope.launch {
            val result = telegramRepo.testConnection(token)
            result.onSuccess { infoMsg ->
                config.botToken = token
                config.chatId = chatId
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        isConfigured = true,
                        connectionMessage = "تمت المزامنة بنجاح! $infoMsg",
                        tokenInput = token,
                        chatIdInput = chatId
                    )
                }
                // Send welcome sync message to Telegram
                val device = deviceManager.getDeviceStatus()
                val greetingMsg = "⚡ <b>تم ربط هاتف جديد بخادم الأوراد بنجاح!</b>\n\n" +
                        "📱 <b>الجهاز:</b> ${device.modelName}\n" +
                        "🔋 <b>البطارية:</b> ${device.batteryPercent}%\n" +
                        "💾 <b>المساحة المتاحة:</b> ${device.freeStorageGB} GB\n\n" +
                        "أرسل <code>/help</code> لعرض قائمة الأوامر المتاحة."
                telegramRepo.sendMessage(token, chatId, greetingMsg)
                TelegramSyncService.startService(getApplication())
                startTelegramPolling()
            }.onFailure { error ->
                // Even if test failed, allow offline saving with alert
                config.botToken = token
                config.chatId = chatId
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        isConfigured = true,
                        connectionMessage = "تم حفظ المفاتيح (تحذير: ${error.message})",
                        tokenInput = token,
                        chatIdInput = chatId
                    )
                }
                startTelegramPolling()
            }
        }
    }

    fun testConnectionInSettings() {
        val token = config.botToken
        val chatId = config.chatId
        if (token.isBlank() || chatId.isBlank()) {
            showActionMessage("يرجى إدخال البيانات أولاً")
            return
        }

        viewModelScope.launch {
            showActionMessage("جاري اختبار الاتصال...")
            val result = telegramRepo.sendMessage(
                token,
                chatId,
                "🔔 <b>اختبار الاتصال بـ الأوراد النقشبندية</b>\nالتطبيق متصل ويعمل بشكل سليم على الهاتف."
            )
            result.onSuccess {
                showActionMessage("تم إرسال رسالة الاختبار بنجاح للتيليجرام!")
            }.onFailure { err ->
                showActionMessage("فشل الاختبار: ${err.message}")
            }
        }
    }

    fun refreshDeviceStatus() {
        val status = deviceManager.getDeviceStatus()
        _uiState.update { it.copy(deviceStatus = status) }
    }

    fun refreshDirectory(directory: File) {
        val files = deviceManager.listFilesInDirectory(directory)
        _uiState.update {
            it.copy(currentDirectory = directory, fileList = files)
        }
    }

    fun navigateUpDirectory() {
        val parent = _uiState.value.currentDirectory.parentFile
        if (parent != null && parent.canRead()) {
            refreshDirectory(parent)
        }
    }

    fun sendDeviceReportToTelegram() {
        val token = config.botToken
        val chatId = config.chatId
        if (token.isBlank() || chatId.isBlank()) {
            showActionMessage("يرجى إعداد بيانات البوت أولاً")
            return
        }

        viewModelScope.launch {
            showActionMessage("جاري إرسال تقرير الهاتف للتيليجرام...")
            val status = deviceManager.getDeviceStatus()
            val report = "📊 <b>تقرير حالة الهاتف الحالي</b>\n\n" +
                    "📱 <b>الموديل:</b> ${status.modelName}\n" +
                    "⚙️ <b>النظام:</b> ${status.androidVersion}\n" +
                    "🔋 <b>مستوى البطارية:</b> ${status.batteryPercent}% ${if (status.isCharging) "⚡ (جاري الشحن)" else ""}\n" +
                    "💾 <b>التخزين المتاح:</b> ${status.freeStorageGB} GB من أصل ${status.totalStorageGB} GB\n" +
                    "📂 <b>المجلد الحالي:</b> <code>${_uiState.value.currentDirectory.name}</code>"

            val res = telegramRepo.sendMessage(token, chatId, report)
            res.onSuccess {
                showActionMessage("تم إرسال تقرير الهاتف للتيليجرام بنجاح!")
                addRemoteLog("تم إرسال تقرير الهاتف إلى التيليجرام")
            }.onFailure {
                showActionMessage("فشل الإرسال: ${it.message}")
            }
        }
    }

    fun sendRecentPhotosToTelegram() {
        val token = config.botToken
        val chatId = config.chatId
        if (token.isBlank() || chatId.isBlank()) {
            showActionMessage("يرجى إعداد بيانات البوت أولاً")
            return
        }

        viewModelScope.launch {
            showActionMessage("جاري إرسال أحدث الصور للتيليجرام دفعة واحدة...")
            val photos = deviceManager.getRecentPhotos(10)
            if (photos.isEmpty()) {
                showActionMessage("لم يتم العثور على صور حديثة")
                return@launch
            }

            val res = telegramRepo.sendMediaGroup(token, chatId, photos)
            if (res.isSuccess) {
                showActionMessage("تم إرسال ${photos.size} صور دفعة واحدة بنجاح!")
                addRemoteLog("تم إرسال ${photos.size} صور دفعة واحدة")
            } else {
                showActionMessage("فشل إرسال الصور")
            }
        }
    }

    fun sendFileToTelegram(fileItem: FileItem) {
        val token = config.botToken
        val chatId = config.chatId
        if (token.isBlank() || chatId.isBlank()) {
            showActionMessage("يرجى إعداد بيانات البوت أولاً")
            return
        }

        if (fileItem.isDirectory) {
            refreshDirectory(fileItem.file)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFile = true) }
            showActionMessage("جاري رفع الملف ${fileItem.name} للتيليجرام...")

            val res = if (fileItem.name.lowercase().endsWith(".jpg") ||
                fileItem.name.lowercase().endsWith(".jpeg") ||
                fileItem.name.lowercase().endsWith(".png")
            ) {
                telegramRepo.sendPhoto(token, chatId, fileItem.file, "📄 صورة: ${fileItem.name}")
            } else {
                telegramRepo.sendDocument(token, chatId, fileItem.file, "📄 ملف: ${fileItem.name}")
            }

            _uiState.update { it.copy(isUploadingFile = false) }
            res.onSuccess {
                showActionMessage("تم رفع وإرسال ${fileItem.name} للتيليجرام بنجاح!")
                addRemoteLog("تم رفع الملف: ${fileItem.name}")
            }.onFailure { err ->
                showActionMessage("فشل رفع الملف: ${err.message}")
            }
        }
    }

    // Tasbeeh functions
    fun incrementTasbeeh() {
        val current = _uiState.value.tasbeehCount + 1
        val target = _uiState.value.tasbeehTarget
        _uiState.update { it.copy(tasbeehCount = current) }

        if (current >= target && target > 0) {
            saveTasbeehSession()
        }
    }

    fun resetTasbeeh() {
        _uiState.update { it.copy(tasbeehCount = 0) }
    }

    fun setTasbeehPreset(title: String, target: Int) {
        _uiState.update { it.copy(tasbeehTitle = title, tasbeehTarget = target, tasbeehCount = 0) }
    }

    fun saveTasbeehSession() {
        val count = _uiState.value.tasbeehCount
        val target = _uiState.value.tasbeehTarget
        val title = _uiState.value.tasbeehTitle
        if (count == 0) return

        viewModelScope.launch {
            tasbeehDao.insertLog(
                TasbeehEntity(
                    title = title,
                    count = count,
                    target = target
                )
            )
            showActionMessage("تم حفظ الورد في سجل المسبحة!")
            _uiState.update { it.copy(tasbeehCount = 0) }
        }
    }

    // Awrad functions
    fun toggleAwradItem(sectionId: String, itemId: String) {
        val currentSections = _uiState.value.awradSections
        val updatedSections = currentSections.map { sec ->
            if (sec.id == sectionId) {
                val updatedItems = sec.items.map { item ->
                    if (item.id == itemId) {
                        val newCount = if (item.currentCount < item.countTarget) item.countTarget else 0
                        item.copy(
                            currentCount = newCount,
                            isCompleted = newCount >= item.countTarget
                        )
                    } else item
                }
                sec.copy(items = updatedItems)
            } else sec
        }
        _uiState.update { it.copy(awradSections = updatedSections) }
    }

    private fun startTelegramPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val token = config.botToken
                if (token.isNotBlank() && config.isAutoSyncEnabled) {
                    try {
                        val updates = telegramRepo.getUpdates(token, lastUpdateOffset)
                        for (up in updates) {
                            lastUpdateOffset = up.updateId + 1
                            handleTelegramCommand(up)
                        }
                    } catch (e: Exception) {
                        Log.e("MainVM", "Polling error", e)
                    }
                }
                delay(4000)
            }
        }
    }

    private suspend fun handleTelegramCommand(update: com.example.data.TelegramUpdate) {
        val text = update.text?.trim() ?: ""
        val chatId = update.chatId
        val token = config.botToken
        if (text.isBlank() || chatId.isBlank()) return

        val deviceName = Build.MODEL ?: "Android Device"
        val deviceTag = "📱 <b>[$deviceName]</b>"

        addRemoteLog("تم استلام أمر من تيليجرام: $text")

        when {
            text.startsWith("/start") || text.startsWith("/help") -> {
                val helpText = "$deviceTag <b>أوامر التحكم بـ الأوراد الشريفة والهاتف:</b>\n\n" +
                        "▫️ <code>/devices</code> - إظهار اسم هذا الهاتف المعرف\n" +
                        "▫️ <code>/status</code> - عرض حالة البطارية والمساحة والموديل\n" +
                        "▫️ <code>/photos [عدد]</code> - إرسال أحدث الصور من معرض الهاتف (مثال: /photos 5)\n" +
                        "▫️ <code>/files</code> - عرض قائمة الملفات في الهاتف\n" +
                        "▫️ <code>/get &lt;اسم_الملف أو الرقم&gt;</code> - سحب ملف محدد وإرساله للتيليجرام\n" +
                        "▫️ <code>/ping</code> - اختبار استجابة التطبيق والهاتف\n" +
                        "▫️ <code>/awrad</code> - إرسال ورد اليوم الشريف"
                telegramRepo.sendMessage(token, chatId, helpText)
            }
            text.startsWith("/devices") || text.startsWith("/device") || text.startsWith("/ping") -> {
                telegramRepo.sendMessage(token, chatId, "$deviceTag 🟢 <b>التطبيق متصل وقيد العمل بنجاح على هذا الهاتف</b>")
            }
            text.startsWith("/status") -> {
                val status = deviceManager.getDeviceStatus()
                val reply = "$deviceTag 📊 <b>تقرير حالة الجهاز:</b>\n\n" +
                        "📱 <b>الموديل:</b> ${status.modelName}\n" +
                        "⚙️ <b>النظام:</b> ${status.androidVersion}\n" +
                        "🔋 <b>البطارية:</b> ${status.batteryPercent}%\n" +
                        "💾 <b>المساحة المتاحة:</b> ${status.freeStorageGB} GB / ${status.totalStorageGB} GB"
                telegramRepo.sendMessage(token, chatId, reply)
            }
            text.startsWith("/photos") || text.startsWith("/gallery") -> {
                val parts = text.split(" ")
                val count = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 10) ?: 3
                telegramRepo.sendMessage(token, chatId, "$deviceTag 📸 جاري جلب أحدث $count صور من معرض الهاتف...")
                val photos = deviceManager.getRecentPhotos(count)
                if (photos.isEmpty()) {
                    telegramRepo.sendMessage(token, chatId, "$deviceTag ❌ لم يتم العثور على صور في معرض الهاتف")
                } else {
                    for (p in photos) {
                        telegramRepo.sendPhoto(token, chatId, p, "$deviceTag 📸 صورة: ${p.name}")
                    }
                }
            }
            text.startsWith("/files") || text.startsWith("/ls") -> {
                val currentDir = _uiState.value.currentDirectory
                val fileList = deviceManager.listFilesInDirectory(currentDir).take(15)
                if (fileList.isEmpty()) {
                    telegramRepo.sendMessage(token, chatId, "$deviceTag 📂 المجلد الحالي (${currentDir.name}) فارغ")
                } else {
                    val sb = StringBuilder("$deviceTag 📂 <b>الملفات في المجلد (${currentDir.name}):</b>\n\n")
                    fileList.forEachIndexed { idx, f ->
                        val icon = if (f.isDirectory) "📁" else "📄"
                        sb.append("${idx + 1}. $icon <code>${f.name}</code> (${f.formattedSize()})\n")
                    }
                    sb.append("\n💡 لسحب أي ملف أرسل: <code>/get اسم_الملف</code> أو <code>/get الرقم</code>")
                    telegramRepo.sendMessage(token, chatId, sb.toString())
                }
            }
            text.startsWith("/get") -> {
                val arg = text.removePrefix("/get").trim()
                if (arg.isBlank()) {
                    telegramRepo.sendMessage(token, chatId, "$deviceTag ❌ يرجى تحديد اسم الملف أو رقمه بعد الأمر /get")
                } else {
                    val currentDir = _uiState.value.currentDirectory
                    val fileList = deviceManager.listFilesInDirectory(currentDir)
                    val targetFileItem = if (arg.toIntOrNull() != null) {
                        val index = arg.toInt() - 1
                        fileList.getOrNull(index)
                    } else {
                        fileList.find { it.name.contains(arg, ignoreCase = true) }
                    }

                    if (targetFileItem != null && !targetFileItem.isDirectory) {
                        telegramRepo.sendMessage(token, chatId, "$deviceTag 🚀 جاري إرسال الملف: ${targetFileItem.name}...")
                        val result = telegramRepo.sendDocument(token, chatId, targetFileItem.file, "📄 ملف مسحوب: ${targetFileItem.name}")
                        if (result.isSuccess && result.getOrDefault(false)) {
                            telegramRepo.sendMessage(token, chatId, "$deviceTag ✅ تم إرسال الملف بنجاح!")
                        } else {
                            telegramRepo.sendMessage(token, chatId, "$deviceTag ❌ فشل إرسال الملف")
                        }
                    } else {
                        telegramRepo.sendMessage(token, chatId, "$deviceTag ❌ لم يتم العثور على ملف يطابق: $arg")
                    }
                }
            }
            text.startsWith("/awrad") -> {
                val awradText = "$deviceTag 📿 <b>الورد اليومي النقشبندي الشريف:</b>\n\n" +
                        "1. الاستغفار النقشبندي x100\n" +
                        "2. الفاتحة الشريفة x7\n" +
                        "3. سورة الشرح x7\n" +
                        "4. سورة الإخلاص x11\n" +
                        "5. الصلاة على النبي ﷺ x100\n" +
                        "6. ذكر اسم الذات (الله) x1500"
                telegramRepo.sendMessage(token, chatId, awradText)
            }
        }
    }

    private fun addRemoteLog(log: String) {
        val currentLogs = _uiState.value.remoteLogHistory.toMutableList()
        currentLogs.add(0, "[${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}] $log")
        if (currentLogs.size > 20) currentLogs.removeAt(currentLogs.size - 1)
        _uiState.update { it.copy(remoteLogHistory = currentLogs) }
    }

    private fun showActionMessage(msg: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionMessage = msg) }
            delay(3500)
            _uiState.update { it.copy(actionMessage = null) }
        }
    }
}
