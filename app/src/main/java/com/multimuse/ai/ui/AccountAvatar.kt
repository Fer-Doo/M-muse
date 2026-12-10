package com.multimuse.ai.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.multimuse.ai.R

/** Avatar akun: foto profil pilihan pengguna bila ada, selain itu logo M. */
@Composable
fun AccountAvatar(
    account: MuseAccount?,
    label: String,
    size: Dp,
    ringColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    uriOverride: String? = null,
    // v1.9.175: avatar di chat tanpa border ring (permintaan Bos);
    // daftar/kartu/popup profil tetap memakai ring.
    showRing: Boolean = true
) {
    val context = LocalContext.current
    val bitmap = remember(account?.avatarUri, uriOverride) {
        val uriString = uriOverride ?: account?.avatarUri ?: return@remember null
        // v1.9.174: decode tersampel maks ~256px — foto profil ukuran
        // penuh di-decode di thread utama bisa bikin jank/OOM (app
        // terasa restart sendiri).
        runCatching {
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
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (showRing) Modifier.border(2.dp, ringColor, CircleShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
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
