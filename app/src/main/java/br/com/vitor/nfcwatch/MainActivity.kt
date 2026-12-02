package br.com.vitor.nfcwatch

import android.app.Activity
import android.content.pm.PackageManager
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Bundle
import android.view.Gravity
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity(), NfcAdapter.ReaderCallback {
    private lateinit var tv: TextView
    private var nfc: NfcAdapter? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tv = TextView(this).apply { textSize = 13f; gravity = Gravity.CENTER; setPadding(28, 40, 28, 40) }
        setContentView(ScrollView(this).apply { addView(tv) })
        nfc = NfcAdapter.getDefaultAdapter(this)
    }

    override fun onResume() {
        super.onResume()
        val feature = packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)
        val a = nfc
        val base = "Recurso NFC: ${if (feature) "SIM" else "NAO"}\nAdaptador: ${if (a != null) "SIM" else "NAO (bloqueado)"}"
        if (a == null) { tv.text = "$base\n\nApps nao tem acesso ao leitor NFC."; return }
        if (!a.isEnabled) { tv.text = "$base\nNFC desligado.\nLigue nas configuracoes."; return }
        tv.text = "$base\nNFC ligado\n\nAproxime uma tag..."
        try {
            a.enableReaderMode(this, this,
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V, null)
        } catch (e: Exception) {
            tv.text = "$base\n\nErro ao ativar leitura:\n${e.message}"
        }
    }

    override fun onPause() {
        super.onPause()
        try { nfc?.disableReaderMode(this) } catch (_: Exception) {}
    }

    override fun onTagDiscovered(tag: Tag) {
        val uid = tag.id.joinToString(":") { "%02X".format(it) }
        val techs = tag.techList.joinToString("\n") { it.substringAfterLast('.') }
        var ndef = "sem NDEF"
        try {
            Ndef.get(tag)?.let { n ->
                n.connect()
                val msg: NdefMessage? = n.ndefMessage
                n.close()
                ndef = msg?.records?.joinToString("\n") { r ->
                    val p = r.payload
                    if (r.tnf == android.nfc.NdefRecord.TNF_WELL_KNOWN && r.type.contentEquals(android.nfc.NdefRecord.RTD_TEXT) && p.isNotEmpty()) {
                        val lang = p[0].toInt() and 0x3F
                        String(p, 1 + lang, p.size - 1 - lang, Charsets.UTF_8)
                    } else if (r.toUri() != null) r.toUri().toString()
                    else String(p, Charsets.UTF_8)
                } ?: "NDEF vazio"
            }
        } catch (e: Exception) { ndef = "erro NDEF: ${e.message}" }
        runOnUiThread { tv.text = "TAG LIDA!\n\nUID:\n$uid\n\nTipos:\n$techs\n\nConteudo:\n$ndef" }
    }
}
