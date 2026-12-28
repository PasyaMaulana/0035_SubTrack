package com.example.subtrack

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.subtrack.view.navigation.SubTrackNavGraph
import com.example.subtrack.view.theme.SubTrackTheme

class MainActivity : ComponentActivity() {

    // Hasil permintaan izin jaringan lokal; jika ditolak, beri tahu user
    private val requestLocalNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            if (!allowed) {
                Toast.makeText(this, R.string.local_network_permission, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkLocalNetworkPermission()
        setContent {
            SubTrackTheme {
                SubTrackNavGraph()
            }
        }
    }

    // Android 17 (API 37) mewajibkan izin runtime untuk mengakses server di jaringan lokal
    private fun checkLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) return
        val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            requestLocalNetworkPermission.launch(permission)
        }
    }
}
