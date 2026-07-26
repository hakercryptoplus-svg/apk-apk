package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class TelegramRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(botToken: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.telegram.org/bot$botToken/getMe"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JSONObject(bodyString)
                if (json.optBoolean("ok")) {
                    val result = json.optJSONObject("result")
                    val firstName = result?.optString("first_name", "Bot") ?: "Bot"
                    val username = result?.optString("username", "") ?: ""
                    Result.success("تم الاتصال بنجاح مع البوت: $firstName (@$username)")
                } else {
                    Result.failure(Exception(json.optString("description", "فشل الاتصال بالبوت")))
                }
            } else {
                Result.failure(Exception("خطأ في رمز البوت (HTTP ${response.code})"))
            }
        } catch (e: Exception) {
            Log.e("TelegramRepo", "Error testing connection", e)
            Result.failure(Exception("خطأ في الاتصال بالشبكة: ${e.localizedMessage}"))
        }
    }

    suspend fun sendMessage(
        botToken: String,
        chatId: String,
        messageText: String,
        inlineKeyboard: JSONArray? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.telegram.org/bot$botToken/sendMessage"
            val jsonBody = JSONObject().apply {
                put("chat_id", chatId)
                put("text", messageText)
                put("parse_mode", "HTML")
                if (inlineKeyboard != null) {
                    put("reply_markup", JSONObject().put("inline_keyboard", inlineKeyboard))
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val request = Request.Builder().url(url).post(requestBody).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful && JSONObject(bodyString).optBoolean("ok")) {
                Result.success(true)
            } else {
                Result.failure(Exception("فشل إرسال الرسالة"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun editMessageText(
        botToken: String,
        chatId: String,
        messageId: Long,
        messageText: String,
        inlineKeyboard: JSONArray? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.telegram.org/bot$botToken/editMessageText"
            val jsonBody = JSONObject().apply {
                put("chat_id", chatId)
                put("message_id", messageId)
                put("text", messageText)
                put("parse_mode", "HTML")
                if (inlineKeyboard != null) {
                    put("reply_markup", JSONObject().put("inline_keyboard", inlineKeyboard))
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val request = Request.Builder().url(url).post(requestBody).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful && JSONObject(bodyString).optBoolean("ok")) {
                Result.success(true)
            } else {
                // If edit fails (e.g. message unchanged or too old), send a new message
                sendMessage(botToken, chatId, messageText, inlineKeyboard)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun answerCallbackQuery(
        botToken: String,
        callbackQueryId: String,
        text: String = ""
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.telegram.org/bot$botToken/answerCallbackQuery"
            val jsonBody = JSONObject().apply {
                put("callback_query_id", callbackQueryId)
                if (text.isNotBlank()) {
                    put("text", text)
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val request = Request.Builder().url(url).post(requestBody).build()
            client.newCall(request).execute()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendDocument(
        botToken: String,
        chatId: String,
        file: File,
        caption: String = ""
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("الملف غير موجود"))
            }

            val url = "https://api.telegram.org/bot$botToken/sendDocument"
            val fileBody = file.asRequestBody("application/octet-stream".toMediaTypeOrNull())

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId)
                .addFormDataPart("caption", caption)
                .addFormDataPart("document", file.name, fileBody)
                .build()

            val request = Request.Builder().url(url).post(requestBody).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful && JSONObject(bodyString).optBoolean("ok")) {
                Result.success(true)
            } else {
                Result.failure(Exception("فشل إرسال الملف إلى التيليجرام"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPhoto(
        botToken: String,
        chatId: String,
        file: File,
        caption: String = ""
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) {
                return@withContext Result.failure(Exception("الصورة غير موجودة"))
            }

            val url = "https://api.telegram.org/bot$botToken/sendPhoto"
            val fileBody = file.asRequestBody("image/*".toMediaTypeOrNull())

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId)
                .addFormDataPart("caption", caption)
                .addFormDataPart("photo", file.name, fileBody)
                .build()

            val request = Request.Builder().url(url).post(requestBody).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful && JSONObject(bodyString).optBoolean("ok")) {
                Result.success(true)
            } else {
                sendDocument(botToken, chatId, file, caption)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMediaGroup(
        botToken: String,
        chatId: String,
        photos: List<File>
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val validFiles = photos.filter { it.exists() }.take(10)
            if (validFiles.isEmpty()) return@withContext Result.failure(Exception("لا توجد صور صالحة"))

            val url = "https://api.telegram.org/bot$botToken/sendMediaGroup"
            val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
            builder.addFormDataPart("chat_id", chatId)

            val mediaArray = JSONArray()
            validFiles.forEachIndexed { index, file ->
                val attachName = "photo_$index"
                val mediaObj = JSONObject().apply {
                    put("type", "photo")
                    put("media", "attach://$attachName")
                    if (index == 0) {
                        put("caption", "📸 دفعة صور مسحوبة من الهاتف (${validFiles.size} صور)")
                    }
                }
                mediaArray.put(mediaObj)

                val fileBody = file.asRequestBody("image/*".toMediaTypeOrNull())
                builder.addFormDataPart(attachName, file.name, fileBody)
            }

            builder.addFormDataPart("media", mediaArray.toString())

            val request = Request.Builder().url(url).post(builder.build()).build()
            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful && JSONObject(bodyString).optBoolean("ok")) {
                Result.success(true)
            } else {
                // Fallback: send individually in parallel
                for (f in validFiles) {
                    sendPhoto(botToken, chatId, f)
                }
                Result.success(true)
            }
        } catch (e: Exception) {
            Log.e("TelegramRepo", "Error sending media group", e)
            Result.failure(e)
        }
    }

    suspend fun getUpdates(botToken: String, offset: Long): List<TelegramUpdate> =
        withContext(Dispatchers.IO) {
            val updates = mutableListOf<TelegramUpdate>()
            try {
                val url = "https://api.telegram.org/bot$botToken/getUpdates?offset=$offset&timeout=5"
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val bodyString = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val json = JSONObject(bodyString)
                    if (json.optBoolean("ok")) {
                        val resultArr: JSONArray = json.optJSONArray("result") ?: JSONArray()
                        for (i in 0 until resultArr.length()) {
                            val obj = resultArr.getJSONObject(i)
                            val updateId = obj.optLong("update_id")

                            val message = obj.optJSONObject("message")
                            val callbackQuery = obj.optJSONObject("callback_query")

                            if (message != null) {
                                val text = message.optString("text", "")
                                val chatId = message.optJSONObject("chat")?.optLong("id")?.toString() ?: ""
                                val msgId = message.optLong("message_id")
                                updates.add(
                                    TelegramUpdate(
                                        updateId = updateId,
                                        chatId = chatId,
                                        text = text,
                                        callbackQueryId = null,
                                        callbackData = null,
                                        messageId = msgId
                                    )
                                )
                            } else if (callbackQuery != null) {
                                val cbId = callbackQuery.optString("id", "")
                                val cbData = callbackQuery.optString("data", "")
                                val cbMsg = callbackQuery.optJSONObject("message")
                                val chatId = cbMsg?.optJSONObject("chat")?.optLong("id")?.toString() ?: ""
                                val msgId = cbMsg?.optLong("message_id")
                                updates.add(
                                    TelegramUpdate(
                                        updateId = updateId,
                                        chatId = chatId,
                                        text = null,
                                        callbackQueryId = cbId,
                                        callbackData = cbData,
                                        messageId = msgId
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TelegramRepo", "Error fetching updates", e)
            }
            updates
        }
}

data class TelegramUpdate(
    val updateId: Long,
    val chatId: String,
    val text: String?,
    val callbackQueryId: String?,
    val callbackData: String?,
    val messageId: Long?
)
