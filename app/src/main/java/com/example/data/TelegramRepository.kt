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
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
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

    suspend fun sendMessage(botToken: String, chatId: String, messageText: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.telegram.org/bot$botToken/sendMessage"
                val jsonBody = JSONObject().apply {
                    put("chat_id", chatId)
                    put("text", messageText)
                    put("parse_mode", "HTML")
                }

                val requestBody = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
                val request = Request.Builder().url(url).post(requestBody).build()
                val response = client.newCall(request).execute()
                val bodyString = response.body?.string() ?: ""

                if (response.isSuccessful) {
                    val json = JSONObject(bodyString)
                    if (json.optBoolean("ok")) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception(json.optString("description", "فشل إرسال الرسالة")))
                    }
                } else {
                    Result.failure(Exception("فشل إرسال الرسالة (HTTP ${response.code})"))
                }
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
                // Fallback to sendDocument if photo API fails
                sendDocument(botToken, chatId, file, caption)
            }
        } catch (e: Exception) {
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
                            if (message != null) {
                                val text = message.optString("text", "")
                                val from = message.optJSONObject("from")
                                val chatId = message.optJSONObject("chat")?.optLong("id")?.toString() ?: ""
                                updates.add(TelegramUpdate(updateId, chatId, text))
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
    val text: String
)
