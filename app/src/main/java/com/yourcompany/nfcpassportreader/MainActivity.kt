package com.yourcompany.nfcpassportreader

import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var nfcAdapter: NfcAdapter? = null
    private lateinit var readButton: Button
    private lateinit var statusText: TextView
    private lateinit var resultText: TextView

    private val nfcService = NfcPassportService()
    private var isReading = false

    companion object {
        private const val NFC_PERMISSION_REQUEST_CODE = 1001
    }

    private fun checkNfcPermissions() {
        if (checkSelfPermission(android.Manifest.permission.NFC) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(android.Manifest.permission.NFC),
                NFC_PERMISSION_REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NFC_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // NFC permission granted
                checkNfcSupport()
            } else {
                Toast.makeText(this, "NFC permission denied", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            // Initialize NFC adapter safely
            nfcAdapter = NfcAdapter.getDefaultAdapter(this)

            readButton = findViewById(R.id.read_button)
            statusText = findViewById(R.id.status_text)
            resultText = findViewById(R.id.result_text)

            readButton.setOnClickListener {
                if (isReading) {
                    stopReading()
                } else {
                    startReading()
                }
            }

            checkNfcSupport()
            handleIntent(intent)

        } catch (e: Exception) {
            Toast.makeText(this, "App initialization failed: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        // Enable NFC foreground dispatch when activity resumes
        setupNfcForegroundDispatch()
    }

    override fun onPause() {
        super.onPause()
        // Disable NFC foreground dispatch when activity pauses
        disableNfcForegroundDispatch()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun setupNfcForegroundDispatch() {
        nfcAdapter?.let { adapter ->
            // This enables the app to receive NFC intents even when in foreground
            val intent = Intent(this, javaClass).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            // You'd typically use enableForegroundDispatch here, but it requires PendingIntent
        }
    }

    private fun disableNfcForegroundDispatch() {
        nfcAdapter?.let { adapter ->
            // adapter.disableForegroundDispatch(this)
        }
    }

    private fun checkNfcSupport() {
        if (nfcAdapter == null) {
            statusText.text = "❌ NFC not supported on this device"
            readButton.isEnabled = false
            Toast.makeText(this, "This device does not support NFC", Toast.LENGTH_LONG).show()
        } else if (!nfcAdapter!!.isEnabled) {
            statusText.text = "⚠️ Please enable NFC in settings"
            readButton.isEnabled = true
            Toast.makeText(this, "Please enable NFC in your device settings", Toast.LENGTH_LONG).show()
        } else {
            statusText.text = "✅ Ready to read passport"
            readButton.isEnabled = true
        }
    }

    private fun handleIntent(intent: Intent) {
        if (isReading && NfcAdapter.ACTION_TAG_DISCOVERED == intent.action) {
            val tag = intent.getParcelableExtra<Tag>(NfcAdapter.EXTRA_TAG)
            tag?.let {
                readPassportData(it)
            }
        } else if (NfcAdapter.ACTION_TAG_DISCOVERED == intent.action) {
            statusText.text = "Press 'Start Reading' first, then scan passport"
        }
    }

    private fun startReading() {
        if (nfcAdapter == null || !nfcAdapter!!.isEnabled) {
            Toast.makeText(this, "NFC is not available or enabled", Toast.LENGTH_LONG).show()
            return
        }

        isReading = true
        readButton.text = "Stop Reading"
        statusText.text = "🔍 Hold device near passport chip..."
        resultText.text = "Waiting for passport chip...\n\nMake sure:\n• NFC is enabled\n• Passport is open to data page\n• Hold phone near passport chip"
        Toast.makeText(this, "Hold device near passport chip", Toast.LENGTH_LONG).show()
    }

    private fun stopReading() {
        isReading = false
        readButton.text = "Start Reading"
        statusText.text = "Ready to read passport"
        Toast.makeText(this, "Reading stopped", Toast.LENGTH_SHORT).show()
    }

    private fun readPassportData(tag: Tag) {
        Thread {
            runOnUiThread {
                statusText.text = "📖 Reading passport data..."
            }

            try {
                val passportData = nfcService.readPassportData(tag)

                runOnUiThread {
                    displayPassportData(passportData)
                    stopReading()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    resultText.text = "❌ Error reading passport:\n${e.message}\n\nPlease try again."
                    Toast.makeText(this@MainActivity, "Read error: ${e.message}", Toast.LENGTH_LONG).show()
                    stopReading()
                }
            }
        }.start()
    }

    private fun displayPassportData(data: NfcPassportService.PassportData) {
        val result = """
            📋 PASSPORT CHIP READER
            
            Status: ${data.status}
            
            Document Number: ${data.documentNumber}
            
            Raw Data (Hex):
            ${formatHexData(data.rawData)}
            
            💡 Tips:
            • Hold passport near the back of your device
            • The chip is usually in the back cover or data page
            • Keep the passport still during reading
        """.trimIndent()

        resultText.text = result

        if (data.status.startsWith("Success")) {
            Toast.makeText(this, "✅ Passport data read successfully!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, data.status, Toast.LENGTH_LONG).show()
        }
    }

    private fun formatHexData(hexData: String): String {
        if (hexData.length <= 32) return hexData

        val chunkSize = 32
        return hexData.chunked(chunkSize).joinToString("\n") {
            it.chunked(2).joinToString(" ")
        }
    }
}