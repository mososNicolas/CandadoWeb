package com.personal.candadoweb.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.personal.candadoweb.R

class AppDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        context.getString(R.string.admin_warning)
}
