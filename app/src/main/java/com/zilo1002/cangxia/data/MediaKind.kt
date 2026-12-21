package com.zilo1002.cangxia.data

/**
 * 2.5.1.1: GIF attachments get their own kind ("gif") so the media library, the editor and the
 * reader can animate them instead of showing a still first frame. GIFs picked before this version
 * were stored as plain photos, but their copied file name still ends in ".gif", so [effectiveKind]
 * recognises those too and old letters animate without any database migration. The kind is stored
 * as this plain string in the attachments table and in backups, like every other kind.
 */
object MediaKinds {
    const val GIF = "gif"

    /** True when [path] (a stored file name) ends in ".gif", any case. */
    fun isGifPath(path: String): Boolean =
        path.substringAfterLast('.', "").equals("gif", ignoreCase = true)

    /** The kind a stored row should behave as: a photo whose file is a GIF behaves as a GIF. */
    fun effectiveKind(kind: String, path: String): String =
        if (kind == "photo" && isGifPath(path)) GIF else kind

    /**
     * Kind for a freshly picked file: by MIME type first (the photo picker reports image/gif),
     * falling back to the copied file's extension when the provider reports no usable type.
     * Videos keep their kind; everything else that is not a GIF stays a photo.
     */
    fun kindForPicked(mime: String, fileName: String): String = when {
        mime.startsWith("video") -> "video"
        mime.equals("image/gif", ignoreCase = true) || isGifPath(fileName) -> GIF
        else -> "photo"
    }
}
