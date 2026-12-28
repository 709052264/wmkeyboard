package com.wasimaster.wmkeyboard.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

/** [ActivityResultContracts.PickVisualMedia] for a picture, from the app the user chose ([PicturePicks]). */
internal class PickPicture : ActivityResultContracts.PickVisualMedia() {
    override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
        val photoPicker = super.createIntent(context, input)
        return photoPicker // [strip] 1
    }
}

/** [ActivityResultContracts.PickMultipleVisualMedia] for pictures, from the app the user chose ([PicturePicks]). */
internal class PickPictures : ActivityResultContracts.PickMultipleVisualMedia {
    private val max: Int

    /** As many as Android's photo picker allows, or any number from an app. */
    constructor() : super() {
        max = Int.MAX_VALUE
    }

    constructor(max: Int) : super(max) {
        this.max = max
    }

    override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
        val photoPicker = super.createIntent(context, input)
        return photoPicker // [strip] max
    }
}
