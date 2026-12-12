package com.lumina.weather.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.update.UpdateState
import com.lumina.weather.ui.theme.GlassPill
import com.lumina.weather.ui.theme.GlassSurface

@Composable
fun UpdateHost(viewModel: WeatherViewModel) {
    val state by viewModel.updateState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UpdateState.Available -> UpdateDialog(
            title = "发现新版本 ${s.manifest.versionName}",
            message = s.manifest.updateLog.ifBlank { "这次更新带来了一些细节改进。" },
            confirm = "下载更新",
            dismiss = "稍后",
            onConfirm = viewModel::downloadUpdate,
            onDismiss = viewModel::dismissUpdate
        )
        is UpdateState.Downloading -> UpdateDialog(
            title = "正在下载更新",
            message = "${(s.progress * 100).toInt()}% · ${formatBytes(s.bytes)} / ${formatBytes(s.total)}",
            confirm = null,
            dismiss = null,
            onConfirm = {},
            onDismiss = {},
            progress = s.progress
        )
        is UpdateState.Ready -> UpdateDialog(
            title = "更新已下载",
            message = "点击安装后由系统替换当前版本，数据会保留。",
            confirm = "立即安装",
            dismiss = "稍后",
            onConfirm = viewModel::installUpdate,
            onDismiss = viewModel::dismissUpdate
        )
        is UpdateState.Failed -> UpdateDialog(
            title = "更新没有完成",
            message = s.message,
            confirm = "重试",
            dismiss = "关闭",
            onConfirm = { viewModel.checkForUpdates() },
            onDismiss = viewModel::dismissUpdate
        )
        else -> Unit
    }
}

@Composable
private fun UpdateDialog(
    title: String,
    message: String,
    confirm: String?,
    dismiss: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    progress: Float? = null
) {
    Dialog(
        onDismissRequest = { if (dismiss != null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(26.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "浮光天气 · 更新",
                            fontSize = 9.sp,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 11.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                                .height(5.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.End)
                    ) {
                        if (dismiss != null) {
                            GlassPill(text = dismiss, onClick = onDismiss)
                        }
                        if (confirm != null) {
                            GlassPill(
                                text = confirm,
                                selected = true,
                                onClick = onConfirm
                            )
                        }
                    }
                    Text(
                        text = "更新来自 GitHub Release；安装包会校验 SHA-256。",
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.26f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.0f KB", kb)
}
