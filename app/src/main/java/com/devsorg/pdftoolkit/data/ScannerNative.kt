package com.devsorg.pdftoolkit.data

import android.graphics.Bitmap

internal object ScannerNative {

    val isLoaded: Boolean = runCatching {
        System.loadLibrary("pdftoolkit_native")
        true
    }.getOrDefault(false)

    external fun nativeSharpenBitmap(bitmap: Bitmap, strength: Float)

    external fun nativeCleanDocumentBitmap(
        bitmap: Bitmap,
        bgBitmap: Bitmap,
        blackPoint: Float,
        whitePoint: Float,
        whiteSnap: Float,
        boostSaturation: Boolean,
        bwOnly: Boolean
    )
}

