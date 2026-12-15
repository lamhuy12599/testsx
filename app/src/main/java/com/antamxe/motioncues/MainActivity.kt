package com.antamxe.motioncues

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.antamxe.motioncues.model.DotTheme
import com.antamxe.motioncues.model.LayoutMode
import com.antamxe.motioncues.model.MotionConfig
import com.antamxe.motioncues.model.MotionConfigStore
import com.antamxe.motioncues.overlay.MotionOverlayService
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF2563EB),
                    surface = Color(0xFFFFFFFF),
                    background = Color(0xFFF8FAFC)
                )
            ) {
                AnTamXeScreen()
            }
        }
    }
}

@Composable
fun AnTamXeScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var config by remember { mutableStateOf(MotionConfigStore.load(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        MotionOverlayService.start(context)
        config = config.copy(isOverlayActive = true)
        MotionConfigStore.save(context, config)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                config = MotionConfigStore.load(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun updateConfig(newConfig: MotionConfig) {
        config = newConfig
        MotionConfigStore.save(context, newConfig)
    }

    fun toggleOverlay(enable: Boolean) {
        if (enable && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
            return
        }

        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
            MotionOverlayService.start(context)
        } else {
            MotionOverlayService.stop(context)
        }
        updateConfig(config.copy(isOverlayActive = enable))
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "An Tâm Xe",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Hiển thị các chấm tham chiếu chuyển động đè lên mọi ứng dụng để giảm say xe khi đọc chữ hoặc xem video.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF475569)
            )

            if (!hasOverlayPermission) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cần cấp quyền Hiển thị trên ứng dụng khác",
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = "Android yêu cầu bạn bật quyền này một lần để các chấm có thể nổi trên TikTok, YouTube, Chrome và Bản đồ.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F)
                        )
                        Button(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
                        ) {
                            Text("Mở cài đặt cấp quyền")
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (config.isOverlayActive) "Đang bật lớp phủ chống say xe" else "Lớp phủ đang tắt",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Chạm tay xuyên qua các chấm bình thường",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                    Switch(
                        checked = config.isOverlayActive,
                        onCheckedChange = { toggleOverlay(it) }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Bố cục & Màu sắc chấm", fontWeight = FontWeight.SemiBold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = config.layoutMode == LayoutMode.EDGES,
                            onClick = { updateConfig(config.copy(layoutMode = LayoutMode.EDGES)) },
                            label = { Text("Hai cạnh viền") }
                        )
                        FilterChip(
                            selected = config.layoutMode == LayoutMode.GRID,
                            onClick = { updateConfig(config.copy(layoutMode = LayoutMode.GRID)) },
                            label = { Text("Lưới toàn màn") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = config.dotTheme == DotTheme.ADAPTIVE,
                            onClick = { updateConfig(config.copy(dotTheme = DotTheme.ADAPTIVE)) },
                            label = { Text("Tự thích ứng") }
                        )
                        FilterChip(
                            selected = config.dotTheme == DotTheme.AMBER,
                            onClick = { updateConfig(config.copy(dotTheme = DotTheme.AMBER)) },
                            label = { Text("Hổ phách") }
                        )
                        FilterChip(
                            selected = config.dotTheme == DotTheme.SKY,
                            onClick = { updateConfig(config.copy(dotTheme = DotTheme.SKY)) },
                            label = { Text("Xanh dịu") }
                        )
                    }

                    LabeledSlider(
                        label = "Độ nhạy cảm biến: ${"%.2f".format(config.sensitivity)}x",
                        value = config.sensitivity,
                        range = 0.5f..2.5f,
                        onValueChange = { updateConfig(config.copy(sensitivity = it)) }
                    )

                    LabeledSlider(
                        label = "Kích thước chấm: ${config.dotSizeDp.roundToInt()} dp",
                        value = config.dotSizeDp,
                        range = 7f..18f,
                        onValueChange = { updateConfig(config.copy(dotSizeDp = it)) }
                    )

                    LabeledSlider(
                        label = "Số lượng chấm mỗi cạnh: ${config.dotCount}",
                        value = config.dotCount.toFloat(),
                        range = 3f..10f,
                        onValueChange = { updateConfig(config.copy(dotCount = it.roundToInt())) }
                    )

                    LabeledSlider(
                        label = "Độ rõ hiển thị: ${(config.opacity * 100).roundToInt()}%",
                        value = config.opacity,
                        range = 0.35f..1.0f,
                        onValueChange = { updateConfig(config.copy(opacity = it)) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vệt chuyển động nhẹ", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = config.showTrails,
                            onCheckedChange = { updateConfig(config.copy(showTrails = it)) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { updateConfig(MotionConfig(isOverlayActive = config.isOverlayActive)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Khôi phục thông số mặc định")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
