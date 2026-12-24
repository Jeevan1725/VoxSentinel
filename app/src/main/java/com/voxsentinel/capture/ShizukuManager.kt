package com.voxsentinel.capture

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

class ShizukuManager(
    private val onReady: (ICaptureService) -> Unit,
    private val onError: (String) -> Unit
) {
    private var service: ICaptureService? = null
    private var bound = false

    private val args: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appContext, CaptureUserService::class.java)
        )
            .daemon(false)
            .processNameSuffix("capture")
            .debuggable(true)
            .version(3)   // bump after changing UserService
    }

    private val conn = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val svc = ICaptureService.Stub.asInterface(binder)
            service = svc
            onReady(svc)
        }
        override fun onServiceDisconnected(name: ComponentName) {
            service = null
            onError("UserService disconnected")
        }
    }

    fun bind() {
        if (bound) return
        if (!Shizuku.pingBinder()) {
            onError("Shizuku not running")
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            onError("Shizuku permission not granted")
            return
        }
        Shizuku.bindUserService(args, conn)
        bound = true
    }

    fun unbind() {
        if (!bound) return
        Shizuku.unbindUserService(args, conn, true)
        bound = false
        service = null
    }

    companion object {
        lateinit var appContext: android.content.Context
    }
}
