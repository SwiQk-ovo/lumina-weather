package com.lumina.weather.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra("android.content.pm.extra.STATUS", -1)
        val message = if (status == 0) "更新已安装" else "安装未完成"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
