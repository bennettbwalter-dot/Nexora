package com.godoy.nexora

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.godoy.nexora.capabilities.CameraCatalog
import com.godoy.nexora.capabilities.CapabilityReport
import com.godoy.nexora.capabilities.EncoderCatalog
import com.godoy.nexora.capabilities.ModeCatalog
import com.godoy.nexora.databinding.ActivityDiagnosticsBinding
import com.godoy.nexora.diagnostics.BuildInfo
import com.godoy.nexora.diagnostics.DiagnosticsFormatter

class DiagnosticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticsBinding
    private lateinit var reportText: String
    private val saveDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(reportText) }
            Toast.makeText(this, "Diagnostics saved", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val cameras = CameraCatalog(this).inspect()
        val encoders = EncoderCatalog.inspect()
        val report = CapabilityReport(cameras, encoders, cameras.associate { it.target.cameraId to ModeCatalog.buildModes(it, encoders) })
        reportText = DiagnosticsFormatter.format(report, BuildInfo(Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE))
        binding.diagnosticsText.text = reportText
        binding.copyButton.setOnClickListener {
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("MagicCam diagnostics", reportText))
            Toast.makeText(this, "Diagnostics copied", Toast.LENGTH_SHORT).show()
        }
        binding.saveButton.setOnClickListener { saveDocument.launch("magiccam-diagnostics.txt") }
    }
}
