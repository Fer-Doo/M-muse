package com.multimuse.ai.ui

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.multimuse.ai.R

/** Avatar akun: foto profil pilihan pengguna bila ada, selain itu logo M. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountAvatar(
    account: MuseAccount?,
    label: String,
    size: Dp,
    ringColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    uriOverride: String? = null,
    // v1.9.175: avatar di chat tanpa border ring (permintaan Bos);
    // daftar/kartu/popup profil tetap memakai ring.
    showRing: Boolean = true,
    shape: Shape = CircleShape,
    shadowElevation: Dp = 0.dp
) {
    val context = LocalContext.current
    // v1.9.177: baca revision state supaya avatar recompose begitu
    // marker [foto-profil] diterapkan, dan ambil foto tersimpan
    // langsung di sini (uriOverride dari parent bisa basi karena
    // parent tidak recompose saat foto berubah di latar belakang).
    val photoRevision = com.multimuse.ai.ProfilePhotoStore.revision
    val storedUri = remember(photoRevision, label, account?.detectedName) {
        com.multimuse.ai.ProfilePhotoStore.get(context, label)
            ?: account?.detectedName?.let {
                com.multimuse.ai.ProfilePhotoStore.get(context, it)
            }
    }
    // v1.9.210: decode avatar di IO + cache per URI. Sebelumnya decode
    // jalan di main thread saat komposisi dan AndroidView update
    // men-decode ulang drawable penuh tiap recompose — sumber skipped
    // frames + GC besar saat scroll.
    val uriForBitmap = storedUri ?: uriOverride ?: account?.avatarUri
    val bitmap by produceState<android.graphics.Bitmap?>(
        initialValue = AvatarBitmapCache.get(uriForBitmap),
        uriForBitmap
    ) {
        if (value == null && uriForBitmap != null) {
            value = withContext(Dispatchers.IO) {
                AvatarBitmapCache.load(context, uriForBitmap)
            }
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape)
            .then(if (showRing) Modifier.border(2.dp, ringColor, shape) else Modifier)
            .then(
                if (onClick != null || onLongClick != null) Modifier.combinedClickable(
                    onClick = { onClick?.invoke() },
                    onLongClick = { onLongClick?.invoke() }
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_muse_logo),
                contentDescription = label,
                modifier = Modifier.fillMaxSize().padding(2.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

private object AvatarBitmapCache {
    private val cache = android.util.LruCache<String, android.graphics.Bitmap>(64)

    fun get(uri: String?): android.graphics.Bitmap? =
        uri?.let { synchronized(cache) { cache.get(it) } }

    fun load(
        context: android.content.Context,
        uriString: String
    ): android.graphics.Bitmap? {
        get(uriString)?.let { return it }
        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
        if (decoded != null) synchronized(cache) { cache.put(uriString, decoded) }
        return decoded
    }
}
