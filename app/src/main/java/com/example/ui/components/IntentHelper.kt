package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object IntentHelper {

    fun openUrl(context: Context, rawUrl: String, fallbackError: String = "No app available to open link.") {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "Link is empty.", Toast.LENGTH_SHORT).show()
            return
        }
        val normalized = if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "https://$clean"
        launchSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(normalized)), fallbackError)
    }

    fun openGoogleMapsVenue(context: Context, venue: String) {
        val clean = venue.trim()
        if (clean.isEmpty()) return
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val uri = Uri.parse("https://maps.google.com/?q=$encoded")
        launchSafe(context, Intent(Intent.ACTION_VIEW, uri), "Maps is unavailable on this device.")
    }

    fun composeEmail(context: Context, recipient: String, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(recipient.trim())}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        launchSafe(context, intent, "No email app installed.")
    }

    fun openWhatsAppOrShare(context: Context, recipientPhoneOrHandle: String, body: String) {
        val digits = recipientPhoneOrHandle.filter { it.isDigit() }
        if (digits.length >= 7) {
            val formatted = if (digits.length == 10) "91$digits" else digits
            val url = "https://wa.me/$formatted?text=${URLEncoder.encode(body, "UTF-8")}"
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            try {
                context.startActivity(waIntent)
                return
            } catch (_: Exception) {
                // Fallback to system share sheet
            }
        }
        shareText(context, body, "Share via WhatsApp / Social")
    }

    fun shareText(context: Context, body: String, chooserTitle: String = "Share Draft") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        launchSafe(context, Intent.createChooser(sendIntent, chooserTitle), "No sharing app available.")
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isEmpty()) {
            Toast.makeText(context, "Enter a phone number to dial.", Toast.LENGTH_SHORT).show()
            return
        }
        launchSafe(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")), "Phone dialer unavailable.")
    }

    private fun launchSafe(context: Context, intent: Intent, errorMessage: String) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
        }
    }

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }
}
