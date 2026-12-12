package com.huellitassps.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImagenHelper {
    fun uriToBase64Comprimido(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1024,
        calidad: Int = 80
    ): String? {
        val bytesOriginales = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        if (bytesOriginales.isEmpty()) return null

        val opcionesBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytesOriginales, 0, bytesOriginales.size, opcionesBounds)

        val ancho = opcionesBounds.outWidth
        val alto = opcionesBounds.outHeight
        if (ancho <= 0 || alto <= 0) {
            return Base64.encodeToString(bytesOriginales, Base64.NO_WRAP)
        }

        var inSampleSize = 1
        while ((ancho / inSampleSize) > maxDimension * 2 || (alto / inSampleSize) > maxDimension * 2) {
            inSampleSize *= 2
        }

        val opcionesDecode = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        }
        val bitmapDecodificado = BitmapFactory.decodeByteArray(
            bytesOriginales,
            0,
            bytesOriginales.size,
            opcionesDecode
        ) ?: return Base64.encodeToString(bytesOriginales, Base64.NO_WRAP)

        val mayorLado = max(bitmapDecodificado.width, bitmapDecodificado.height)
        val bitmapFinal = if (mayorLado > maxDimension) {
            val escala = maxDimension.toFloat() / mayorLado.toFloat()
            val nuevoAncho = (bitmapDecodificado.width * escala).toInt().coerceAtLeast(1)
            val nuevoAlto = (bitmapDecodificado.height * escala).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmapDecodificado, nuevoAncho, nuevoAlto, true)
        } else {
            bitmapDecodificado
        }

        val stream = ByteArrayOutputStream()
        bitmapFinal.compress(Bitmap.CompressFormat.JPEG, calidad, stream)
        val bytesComprimidos = stream.toByteArray()

        if (bitmapFinal !== bitmapDecodificado) {
            bitmapDecodificado.recycle()
        }
        bitmapFinal.recycle()

        return Base64.encodeToString(bytesComprimidos, Base64.NO_WRAP)
    }
}