package com.rk.love2d.api

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.annotation.Keep
import dev.cyide.utils.ApplicationContext
import dev.cyide.utils.showToast

@Keep
object EngineAPI {
    private const val TAG = "EngineAPI"

    private fun coerceType(targetType: Class<*>, value: Any?): Any? {
        if (value == null) return null
        if (value is Number) {
            val d = value.toDouble()
            return when (targetType) {
                Int::class.javaPrimitiveType, Int::class.javaObjectType -> d.toInt()
                Float::class.javaPrimitiveType, Float::class.javaObjectType -> d.toFloat()
                Long::class.javaPrimitiveType, Long::class.javaObjectType -> d.toLong()
                Double::class.javaPrimitiveType, Double::class.javaObjectType -> d
                Short::class.javaPrimitiveType, Short::class.javaObjectType -> d.toInt().toShort()
                Byte::class.javaPrimitiveType, Byte::class.javaObjectType -> d.toInt().toByte()
                Boolean::class.javaPrimitiveType, Boolean::class.javaObjectType -> d != 0.0
                String::class.java -> d.toString()
                else -> value
            }
        }
        if (targetType == String::class.java) return value.toString()
        return value
    }

    @Keep
    @JvmStatic
    fun invoke(methodName: String, args: Array<Any?>): Any? {
        val method = javaClass.methods.firstOrNull {
            it.name == methodName && it.parameterTypes.size == args.size
        } ?: throw NoSuchMethodException("Method $methodName with ${args.size} parameters not found in EngineAPI")

        val coerced = method.parameterTypes.zip(args).map { (type, arg) -> coerceType(type, arg) }.toTypedArray()
        return method.invoke(this, *coerced)
    }

    @Keep
    fun toast(msg: String) {
        ApplicationContext.app.showToast(msg)
    }

    @Keep
    fun vibrate(durationMs: Long) {
        val ctx = ApplicationContext.app
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(VibratorManager::class.java))?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(durationMs.coerceAtLeast(1L), VibrationEffect.DEFAULT_AMPLITUDE))
    }

    @Keep
    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ApplicationContext.app.startActivity(intent)
        }.onFailure {
            Log.e(TAG, "Failed to open URL: $url", it)
        }
    }
}
