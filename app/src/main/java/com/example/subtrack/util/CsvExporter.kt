package com.example.subtrack.util

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import com.example.subtrack.R
import com.example.subtrack.model.dto.Payment
import com.example.subtrack.model.dto.Subscription
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDate

// Membuat laporan CSV (daftar langganan + riwayat pembayaran) di cacheDir/laporan/
// lalu memberi Uri FileProvider supaya file bisa dibagikan lewat Intent.ACTION_SEND.
class CsvExporter(context: Context) {

    // applicationContext supaya tidak menahan Activity
    private val appContext = context.applicationContext

    // Tulis file laporan. pembayaran = riwayat per id langganan.
    // Mengembalikan Uri untuk dibagikan, atau null jika file gagal ditulis.
    suspend fun createReport(
        subscriptionList: List<Subscription>,
        payment: Map<Int, List<Payment>>
    ): Uri? = withContext(Dispatchers.IO) {
        val today = LocalDate.now().toString() // YYYY-MM-DD
        val folder = File(appContext.cacheDir, FOLDER_NAME)
        val file = File(folder, "$FILE_NAME_PREFIX$today.csv")
        try {
            // Laporan lama dihapus supaya cache tidak menumpuk
            folder.mkdirs()
            folder.listFiles()?.forEach { it.delete() }

            val content = buildCsv(subscriptionList, payment, today)
            // BOM UTF-8 di awal file supaya Excel membaca huruf non-ASCII dengan benar
            file.outputStream().use { output ->
                output.write(BOM_UTF8)
                output.write(content.toByteArray(Charsets.UTF_8))
            }
            FileProvider.getUriForFile(appContext, "${appContext.packageName}$AUTHORITY_SUFFIX", file)
        } catch (e: IOException) {
            file.delete()
            null
        } catch (e: IllegalArgumentException) {
            // Folder tidak terdaftar di file_paths.xml
            file.delete()
            null
        }
    }

    // Susun isi CSV: judul, tabel langganan, baris kosong, tabel pembayaran
    private fun buildCsv(
        subscriptionList: List<Subscription>,
        payment: Map<Int, List<Payment>>,
        today: String
    ): String = buildString {
        row(text(R.string.csv_report_title))
        row(text(R.string.csv_export_date), today)
        row()

        row(text(R.string.csv_subscriptions_title))
        row(
            text(R.string.csv_column_service),
            text(R.string.csv_column_category),
            text(R.string.csv_column_plan),
            text(R.string.csv_column_price),
            text(R.string.csv_column_cycle),
            text(R.string.csv_column_status),
            text(R.string.csv_column_start_date),
            text(R.string.csv_column_next_bill),
            text(R.string.csv_column_method)
        )
        subscriptionList.forEach { subscription ->
            row(
                subscription.service?.name.orEmpty(),
                subscription.service?.category?.let { text(it.label) }.orEmpty(),
                subscription.planName,
                // Angka tanpa pemisah ribuan supaya bisa dijumlah di Excel
                subscription.price.toString(),
                text(subscription.billingCycle.label),
                text(subscription.status.label),
                subscription.startDate,
                subscription.nextBillingDate.orEmpty(),
                subscription.paymentMethod.orEmpty()
            )
        }
        row()

        row(text(R.string.csv_payments_title))
        row(
            text(R.string.csv_column_service),
            text(R.string.csv_column_payment_date),
            text(R.string.csv_column_amount),
            text(R.string.csv_column_method),
            text(R.string.csv_column_notes)
        )
        subscriptionList.forEach { subscription ->
            payment[subscription.id].orEmpty().forEach { paymentItem ->
                row(
                    subscription.service?.name.orEmpty(),
                    paymentItem.paidAt,
                    paymentItem.amount.toString(),
                    paymentItem.method.orEmpty(),
                    paymentItem.note.orEmpty()
                )
            }
        }
    }

    private fun text(@StringRes id: Int): String = appContext.getString(id)

    // Satu baris CSV; baris diakhiri CRLF sesuai format CSV (RFC 4180)
    private fun StringBuilder.row(vararg columns: String) {
        append(columns.joinToString(SEPARATOR.toString()) { escapeCsv(it) })
        append(LINE_ENDING)
    }

    companion object {
        private const val FOLDER_NAME = "laporan"
        private const val FILE_NAME_PREFIX = "laporan_subtrack_"
        // Harus sama dengan android:authorities di AndroidManifest
        private const val AUTHORITY_SUFFIX = ".fileprovider"
        // Pemisah kolom titik koma: sesuai pengaturan wilayah Indonesia di Excel (koma dipakai untuk desimal)
        private const val SEPARATOR = ';'
        private const val LINE_ENDING = "\r\n"
        private val BOM_UTF8 = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

        // Karakter awal yang dianggap rumus oleh Excel (=, +, -, @)
        private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@')

        // Escape satu nilai CSV:
        // - teks yang diawali karakter rumus diberi petik satu supaya Excel tidak menjalankannya sebagai rumus
        // - nilai yang mengandung pemisah kolom (titik koma), kutip, atau baris baru dibungkus kutip,
        //   kutip di dalamnya digandakan
        fun escapeCsv(value: String): String {
            val safe = if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES && value.toLongOrNull() == null) {
                "'$value"
            } else {
                value
            }
            val needsQuoting = safe.any { it == SEPARATOR || it == '"' || it == '\n' || it == '\r' }
            return if (needsQuoting) "\"${safe.replace("\"", "\"\"")}\"" else safe
        }
    }
}
