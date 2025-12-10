package com.example.nfclogin

import android.app.Activity
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Bundle
import android.util.Log

class NfcTagReaderActivity : Activity() {

    companion object {
        const val ACTION_PASTE_DATA = "com.example.nfclogin.ACTION_PASTE_DATA"
        const val EXTRA_TEXT_DATA = "com.example.nfclogin.EXTRA_TEXT_DATA"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action == NfcAdapter.ACTION_NDEF_DISCOVERED) {
            val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
            }

            tag?.let { processNfcTag(it) }
        }

        // This activity is transparent and should finish immediately.
        finish()
    }

    private fun processNfcTag(tag: Tag) {
        val ndef = Ndef.get(tag)
        try {
            ndef?.connect()
            val ndefMessage = ndef?.ndefMessage
            ndefMessage?.records?.firstOrNull()?.let { record ->
                val payload = record.payload
                if (payload.isNotEmpty()) {
                    val statusByte = payload[0].toInt()
                    val languageCodeLength = statusByte and 0x3F
                    val text = String(payload, languageCodeLength + 1, payload.size - languageCodeLength - 1, Charsets.UTF_8)

                    Log.i("NfcTagReaderActivity", "NFC Tag Read: $text")

                    // Send the data to our accessibility service
                    val serviceIntent = Intent(this, NfcAccessibilityService::class.java).apply {
                        action = ACTION_PASTE_DATA
                        putExtra(EXTRA_TEXT_DATA, text)
                    }
                    startService(serviceIntent)
                }
            }
        } catch (e: Exception) {
            Log.e("NfcTagReaderActivity", "Error processing NFC tag", e)
        } finally {
            ndef?.close()
        }
    }
}