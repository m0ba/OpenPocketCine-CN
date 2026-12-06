package com.opencapture.openpocketcine.watch

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.opencapture.openpocketcine.AppModel
import com.opencapture.openpocketcine.LiveDesign

/**
 * Small phone-side control surface for the integrated watch relay.
 *
 * It is intentionally only shown outside the live monitor, so it cannot cover the camera
 * controls. The watch itself is configured with the address shown here; 8765 is fixed for the
 * first test release.
 */
@Composable
fun WatchRelayPanel(model: AppModel, relay: WatchRelayCoordinator) {
    val shell by model.shell.state.collectAsState()
    if (shell.monitor != null) return

    var open by remember { mutableStateOf(false) }
    val enabled = relay.enabled
    val running = relay.running
    val status = relay.status
    val address = relay.serverAddress
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Row(
            modifier = Modifier
                .background(Color(0xE61A1B20), RoundedCornerShape(18.dp))
                .clickable(role = Role.Button) { open = true }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(24.dp).background(Color(0xFF24262D), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Watch,
                    contentDescription = null,
                    tint = LiveDesign.accent,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.width(7.dp))
            Text("手表遥控", color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.width(7.dp))
            Box(
                modifier = Modifier.size(6.dp).background(
                    when {
                        running -> Color(0xFF34D399)
                        enabled -> Color(0xFFFFB020)
                        else -> Color(0xFF6B6E78)
                    },
                    CircleShape,
                ),
            )
        }
    }

    if (open) {
        Dialog(onDismissRequest = { open = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF17181C),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("手表遥控", color = Color.White)
                    Text("把 Pocket 4 Pro 的画面以 2 秒 1 帧发送到 Watch S3，并接收拍照/录制命令。", color = Color(0xFFB8BBC5))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (enabled) "已开启" else "已关闭", color = Color.White)
                            Text(if (running) "前台服务运行中" else "打开 App 后才会运行", color = Color(0xFF8E919B))
                        }
                        Switch(checked = enabled, onCheckedChange = relay::setEnabled)
                    }
                    Text("服务器地址", color = Color(0xFF8E919B))
                    Text(address, color = Color(0xFFFFCC00))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("OpenPocketCine Watch Relay", address))
                            copied = true
                        }) {
                            Text(if (copied) "已复制" else "复制地址")
                        }
                        Button(onClick = { open = false }) { Text("关闭") }
                    }
                    Text(
                        text = when {
                            status?.connected == true -> "相机：已连接"
                            status != null -> "相机：等待连接"
                            else -> "相机：等待状态"
                        },
                        color = if (status?.connected == true) Color(0xFF34D399) else Color(0xFFFFB020),
                    )
                    Text("提示：手机和手表必须在同一网络；手机端保持 OpenPocketCine 在前台。", color = Color(0xFF8E919B))
                }
            }
        }
    }
}


/** Full-width content for Operator Setup → 手表遥控. */
@Composable
fun WatchRelaySettingsContent(relay: WatchRelayCoordinator) {
    val enabled = relay.enabled
    val running = relay.running
    val status = relay.status
    val address = relay.serverAddress
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF17181C),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("手表遥控", color = Color.White, fontSize = 17.sp)
            Text("把 Pocket 4 Pro 的画面以 2 秒 1 帧发送到 Watch S3，并接收拍照/录制命令。", color = Color(0xFFB8BBC5))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (enabled) "已开启" else "已关闭", color = Color.White)
                    Text(if (running) "中继运行中" else "打开 App 后才会运行", color = Color(0xFF8E919B))
                }
                Switch(checked = enabled, onCheckedChange = relay::setEnabled)
            }
            Text("服务器地址", color = Color(0xFF8E919B))
            Text(address, color = Color(0xFFFFCC00), fontSize = 14.sp)
            Button(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("OpenPocketCine Watch Relay", address))
                copied = true
            }) {
                Text(if (copied) "已复制" else "复制地址")
            }
            Text(
                text = when {
                    status?.connected == true -> "相机：已连接"
                    status != null -> "相机：等待连接"
                    else -> "相机：等待状态"
                },
                color = if (status?.connected == true) Color(0xFF34D399) else Color(0xFFFFB020),
            )
            Text("提示：手机和手表必须在同一网络；手机端保持 OpenPocketCine 在前台。", color = Color(0xFF8E919B))
        }
    }
}
