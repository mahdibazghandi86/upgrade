package ir.vandad.upgrade.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDigits
import java.io.File

/**
 * Attachments card used in the note editor and on the day screen:
 * add image/file buttons, small image previews, file name and size,
 * full-screen image view, opening files and deleting with confirmation.
 */
@Composable
fun AttachmentsSection(
    attachments: List<AttachmentEntity>,
    filesDir: File,
    onAddImage: () -> Unit,
    onAddFile: () -> Unit,
    onDelete: (AttachmentEntity) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "اتچ‌ها",
) {
    val context = LocalContext.current
    var previewImage by remember { mutableStateOf<File?>(null) }
    var deleteTarget by remember { mutableStateOf<AttachmentEntity?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = UpgradeColors.Text,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onAddImage,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = UpgradeColors.Blue),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن عکس", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onAddFile,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = UpgradeColors.Blue),
            ) {
                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن فایل", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (attachments.isEmpty()) {
            Text(
                text = "هنوز عکس یا فایلی اضافه نشده است",
                style = MaterialTheme.typography.bodySmall,
                color = UpgradeColors.TextMuted,
            )
        } else {
            attachments.forEach { attachment ->
                val file = remember(attachment.filePath) { File(filesDir, attachment.filePath) }
                AttachmentRow(
                    attachment = attachment,
                    file = file,
                    onOpen = {
                        if (attachment.type == AttachmentType.IMAGE) {
                            previewImage = file
                        } else {
                            openAttachmentFile(context, file, attachment.mimeType)
                        }
                    },
                    onDelete = { deleteTarget = attachment },
                )
            }
        }
    }

    previewImage?.let { file ->
        FullScreenImageDialog(file = file, onDismiss = { previewImage = null })
    }

    deleteTarget?.let { attachment ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = UpgradeColors.Surface,
            titleContentColor = UpgradeColors.Text,
            textContentColor = UpgradeColors.TextMuted,
            title = { Text("حذف اتچ") },
            text = { Text("«${attachment.name}» حذف شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        onDelete(attachment)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UpgradeColors.Red,
                        contentColor = UpgradeColors.Background,
                    ),
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("انصراف", color = UpgradeColors.TextMuted)
                }
            },
        )
    }
}

@Composable
private fun AttachmentRow(
    attachment: AttachmentEntity,
    file: File,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    SurfaceRow {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpen)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (attachment.type == AttachmentType.IMAGE) {
                val thumbnail = remember(attachment.filePath, file.exists()) {
                    decodeSampledBitmap(file, 160)
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(UpgradeColors.Background)
                        .border(1.dp, UpgradeColors.Border, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbnail != null) {
                        Image(
                            bitmap = thumbnail.asImageBitmap(),
                            contentDescription = attachment.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = UpgradeColors.TextMuted,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(UpgradeColors.Background)
                        .border(1.dp, UpgradeColors.Border, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.InsertDriveFile,
                        contentDescription = null,
                        tint = UpgradeColors.Blue,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UpgradeColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (attachment.type == AttachmentType.FILE) {
                    Text(
                        text = formatFileSize(attachment.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = UpgradeColors.TextMuted,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف اتچ",
                    tint = UpgradeColors.Red,
                )
            }
        }
    }
}

@Composable
private fun SurfaceRow(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(UpgradeColors.Background)
            .border(1.dp, UpgradeColors.Border, RoundedCornerShape(10.dp)),
    ) {
        content()
    }
}

/** Full-screen image view with a close button. */
@Composable
fun FullScreenImageDialog(file: File, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val bitmap = remember(file.path, file.exists()) { decodeSampledBitmap(file, 2048) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                )
            } else {
                Text(
                    text = "نمایش این عکس ممکن نشد",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "بستن",
                    tint = Color.White,
                )
            }
        }
    }
}

/** Opens a file attachment in another app through a FileProvider URI. */
fun openAttachmentFile(context: Context, file: File, mimeType: String?) {
    if (!file.exists()) {
        Toast.makeText(context, "فایل پیدا نشد", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "برنامه‌ای برای باز کردن این فایل پیدا نشد", Toast.LENGTH_SHORT).show()
    }
}

/** Loads a bitmap scaled down so the image is not decoded at full size. */
fun decodeSampledBitmap(file: File, maxSize: Int): Bitmap? {
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, options)
    } catch (_: Exception) {
        null
    }
}

/** File size with Persian digits, for example "۱۲ کیلوبایت". */
fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "${toPersianDigits(bytes.toString())} بایت"
    bytes < 1024 * 1024 -> {
        val kb = bytes / 1024.0
        val text = if (kb >= 10) "%.0f".format(kb) else "%.1f".format(kb)
        "${toPersianDigits(text.replace(".0", ""))} کیلوبایت"
    }
    else -> {
        val mb = bytes / (1024.0 * 1024.0)
        "${toPersianDigits("%.1f".format(mb).replace(".0", ""))} مگابایت"
    }
}
