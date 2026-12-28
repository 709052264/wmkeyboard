package com.wasimaster.wmkeyboard.core.barcode

import java.nio.ByteBuffer

/**
 * What kind of code a scanner read, as the QR scanner names it. Both readers
 * map to it: ML Kit's `Barcode.FORMAT_*` and zxing-cpp's formats, of which
 * zxing-cpp knows more (those land on [OTHER] or on their family, Micro QR on
 * [QR_CODE], ISBN on [EAN_13]).
 */
enum class BarcodeKind {
    QR_CODE, AZTEC, CODABAR, CODE_39, CODE_93, CODE_128, DATA_MATRIX,
    EAN_8, EAN_13, ITF, PDF417, UPC_A, UPC_E, OTHER,
}

