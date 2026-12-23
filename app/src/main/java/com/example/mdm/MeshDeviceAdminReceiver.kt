package com.example.mdm

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

class MeshDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "MeshMDM Device Admin enabled")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.i(TAG, "MeshMDM Device Admin disabled")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling MeshMDM Device Admin turns off authorized remote screen locking."
    }

    companion object {
        private const val TAG = "MeshDeviceAdmin"

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, MeshDeviceAdminReceiver::class.java)
    }
}
