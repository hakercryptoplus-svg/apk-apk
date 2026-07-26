package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IslamicEmerald
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WarmSandBackground

@Composable
fun SettingsScreen(
    currentBotToken: String,
    currentChatId: String,
    actionMessage: String?,
    onSaveCredentials: (token: String, chatId: String) -> Unit,
    onTestConnection: () -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var tokenState by remember { mutableStateOf(currentBotToken) }
    var chatIdState by remember { mutableStateOf(currentChatId) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSandBackground)
            .padding(horizontal = 16.dp)
            .padding(bottom = 80.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))

            // Screen Header
            Text(
                text = "الإعدادات والمزامنة الخادمة",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicEmerald
            )
            Text(
                text = "إدارة بيانات ربط البوت واختبار الاتصال الخادم",
                fontSize = 11.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Credentials Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Shield",
                                tint = IslamicEmerald,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "بيانات اتصال البوت",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Connected",
                            tint = Color(0xFF16A34A)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!isEditing) {
                        Column {
                            Text(
                                text = "رمز الوصول (Bot Token):",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            Text(
                                text = if (currentBotToken.length > 10) "${currentBotToken.take(8)}...${currentBotToken.takeLast(4)}" else currentBotToken.ifEmpty { "غير محدد" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "معرف المزامنة (Chat ID):",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            Text(
                                text = currentChatId.ifEmpty { "غير محدد" },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { isEditing = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_credentials_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Key, contentDescription = "Edit")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تحديث البيانات", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = onTestConnection,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_connection_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IslamicEmerald)
                                ) {
                                    Icon(imageVector = Icons.Default.Send, contentDescription = "Test")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اختبار البوت", fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        // Editing Form
                        Column {
                            OutlinedTextField(
                                value = tokenState,
                                onValueChange = { tokenState = it },
                                label = { Text("رمز البوت (Bot Token)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IslamicEmerald)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = chatIdState,
                                onValueChange = { chatIdState = it },
                                label = { Text("معرف المحادثة (Chat ID)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IslamicEmerald)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { isEditing = false },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("إلغاء")
                                }

                                Button(
                                    onClick = {
                                        onSaveCredentials(tokenState, chatIdState)
                                        isEditing = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IslamicEmerald)
                                ) {
                                    Text("حفظ")
                                }
                            }
                        }
                    }
                }
            }

            actionMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer)
                ) {
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = IslamicEmerald,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bot Commands Reference Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Commands Info",
                            tint = IslamicEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "قائمة أوامر البوت المتاحة",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val commands = listOf(
                        Pair("/status", "عرض تقرير البطارية والمساحة والموديل"),
                        Pair("/photos", "إرسال أحدث الصور من المعرض للتيليجرام"),
                        Pair("/files", "استعراض قائمة ملفات المجلدات"),
                        Pair("/ping", "فحص اتصال واستجابة الهاتف"),
                        Pair("/awrad", "إرسال الورد اليومي النقشبندي")
                    )

                    commands.forEach { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cmd.first,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IslamicEmerald
                            )
                            Text(
                                text = cmd.second,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
