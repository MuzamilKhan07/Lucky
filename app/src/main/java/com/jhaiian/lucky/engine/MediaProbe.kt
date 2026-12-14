package com.jhaiian.lucky.engine

import android.content.Context
import android.net.Uri

fun probeMedia(context: Context, uri: String): MediaInfo? {
    if (!LuckyEngine.isAvailable) return null
    val descriptor = runCatching { context.contentResolver.openFileDescriptor(Uri.parse(uri), "r") }.getOrNull() ?: return null
    return (LuckyEngine.probe(descriptor.detachFd()) as? ProbeResult.Success)?.media
}
