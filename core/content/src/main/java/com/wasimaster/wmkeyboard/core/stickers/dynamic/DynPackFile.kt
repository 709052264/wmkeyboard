package com.wasimaster.wmkeyboard.core.stickers.dynamic

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * The `.wmdynstickers` file: a zip holding one pack.
 *
 * ```
 * pack.json              {"format": "wmkeyboard-dynstickers", "version": 1, "pack": {…}}
 * templates/<id>.json    Lottie documents
 * scenes/<id>.json       the builder's sources, when the builder made them
 * fonts/<file>.ttf       fonts the documents name, by family
 * images/<file>          pictures the documents use
 * ```
 *
 * The manifest is [DynPackMeta]. Paths inside it are relative to the zip's
 * root and never leave it; a template whose file is missing is dropped on
 * import rather than failing the pack.
 */
object DynPackFile {

    const val FORMAT = "wmkeyboard-dynstickers"
    const val FORMAT_VERSION = 1
    const val FILE_EXTENSION = "wmdynstickers"
    const val MIME = "application/zip"
    const val MANIFEST = "pack.json"

    @Serializable
    data class Manifest(
        val format: String = FORMAT,
        val version: Int = FORMAT_VERSION,
        val pack: DynPackMeta,
    )

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
        explicitNulls = false
        prettyPrint = false
        coerceInputValues = true
    }

    /** The pack a `pack.json` describes, or null when it is not one of ours. */
    fun readManifest(text: String): DynPackMeta? {
        val manifest = runCatching { json.decodeFromString(Manifest.serializer(), text) }.getOrNull() ?: return null
        if (manifest.format != FORMAT) return null
        return manifest.pack
    }

    fun writeManifest(pack: DynPackMeta): String = json.encodeToString(Manifest.serializer(), Manifest(pack = pack))

    /** Whether [text] looks like our manifest, cheaply, for routing a picked file. */
    fun isManifest(text: String): Boolean = text.contains("\"$FORMAT\"")

    /**
     * Writes the pack in [dir] (laid out as above) to [out] as a zip. Only the
     * files the manifest names are written, so nothing else in the directory
     * (a staged download, the editor's scratch) leaves the device.
     */
    fun write(dir: File, pack: DynPackMeta, out: OutputStream) {
        ZipOutputStream(out.buffered()).use { zip ->
            val exported = pack.copy(source = PackSource.USER, feedId = null, sourceUrl = null)
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(writeManifest(exported).toByteArray())
            zip.closeEntry()
            val names = LinkedHashSet<String>()
            pack.templates.forEach { template ->
                template.file.takeIf { it.isNotBlank() }?.let(names::add)
                template.scene?.let(names::add)
            }
            pack.fonts.forEach { names += it.file }
            imagesOf(dir).forEach { names += it }
            for (name in names) {
                val file = resolve(dir, name) ?: continue
                if (!file.isFile) continue
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** `images/…` files in [dir], as entry names. */
    private fun imagesOf(dir: File): List<String> =
        File(dir, IMAGES_DIR).listFiles().orEmpty().filter { it.isFile }.map { "$IMAGES_DIR/${it.name}" }

    /**
     * [path] inside [dir], or null when it would land outside it: a manifest
     * is untrusted, and `../` must not reach the rest of the app's files.
     */
    fun resolve(dir: File, path: String): File? {
        if (path.isBlank() || path.startsWith('/') || path.contains('\\')) return null
        val target = File(dir, path)
        val root = dir.canonicalFile
        val canonical = runCatching { target.canonicalFile }.getOrNull() ?: return null
        return canonical.takeIf { it.path.startsWith(root.path + File.separator) }
    }

    const val TEMPLATES_DIR = "templates"
    const val SCENES_DIR = "scenes"
    const val FONTS_DIR = "fonts"
    const val IMAGES_DIR = "images"
}

/**
 * The font list template feeds ship beside their fonts: an Android-style
 * `fonts.xml` `familyset`, mapping family names to files.
 *
 * ```
 * <familyset><family name="DynaPuff"><font weight="400" style="normal">DynaPuff-Black.ttf</font></family></familyset>
 * ```
 *
 * Read with patterns rather than an XML parser: the file is tiny, and this
 * way it reads the same in a unit test as on a phone.
 */
object FontsXml {

    /** Family name → font file names, in document order. */
    fun parse(text: String): Map<String, List<String>> {
        val out = LinkedHashMap<String, MutableList<String>>()
        for (family in FAMILY.findAll(text)) {
            val name = family.groupValues[1].trim()
            if (name.isEmpty()) continue
            val files = FONT.findAll(family.groupValues[2]).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }
            val list = out.getOrPut(name) { ArrayList() }
            files.forEach { if (it !in list) list += it }
        }
        return out
    }

    private val FAMILY = Regex("<family[^>]*\\bname=\"([^\"]*)\"[^>]*>(.*?)</family>", RegexOption.DOT_MATCHES_ALL)
    private val FONT = Regex("<font[^>]*>([^<]*)</font>")
}

