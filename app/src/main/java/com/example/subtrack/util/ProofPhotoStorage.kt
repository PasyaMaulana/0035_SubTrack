package com.example.subtrack.util

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

// Penyimpanan foto bukti pembayaran di penyimpanan internal aplikasi (filesDir/bukti/).
// Server hanya menyimpan nama filenya (proof_file_name), fotonya tetap di perangkat.
class ProofPhotoStorage(context: Context) {

    // applicationContext supaya tidak menahan Activity
    private val appContext = context.applicationContext

    private val folder: File
        get() = File(appContext.filesDir, FOLDER_NAME).apply { mkdirs() }

    // Salin gambar dari Photo Picker ke folder bukti dengan nama unik.
    // Mengembalikan nama file, atau null jika gagal dibaca/disalin.
    suspend fun save(uri: Uri): String? = withContext(Dispatchers.IO) {
        val type = appContext.contentResolver.getType(uri)
        val extension = type?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) } ?: DEFAULT_EXTENSION
        val name = "$PREFIX${UUID.randomUUID()}.$extension"
        val destination = File(folder, name)
        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { source -> destination.outputStream().use { source.copyTo(it) } }
            name
        } catch (e: IOException) {
            destination.delete()
            null
        } catch (e: SecurityException) {
            // Izin baca uri sudah habis
            destination.delete()
            null
        }
    }

    // File dari nama yang tersimpan; null jika kosong atau filenya tidak ada di perangkat ini
    // (contoh: dicatat dari perangkat lain atau aplikasi pernah di-install ulang)
    fun getFile(name: String?): File? {
        if (name.isNullOrBlank()) return null
        return fileFromName(name).takeIf { it.isFile }
    }

    // Hapus file bukti. Operasi file kecil, jadi aman dipanggil juga dari onCleared ViewModel.
    fun delete(name: String?) {
        if (name.isNullOrBlank()) return
        fileFromName(name).delete()
    }

    // File(nama).name membuang bagian folder, supaya nama dari server tidak bisa keluar dari folder bukti
    private fun fileFromName(name: String): File = File(folder, File(name).name)

    private companion object {
        const val FOLDER_NAME = "bukti"
        const val PREFIX = "bukti_"
        const val DEFAULT_EXTENSION = "jpg"
    }
}
