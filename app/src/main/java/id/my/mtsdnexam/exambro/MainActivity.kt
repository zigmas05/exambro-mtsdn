package id.my.mtsdnexam.exambro

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatusKoneksi: TextView
    private lateinit var btnCekKoneksi: Button
    private lateinit var etKonfirmasiMasuk: EditText
    private lateinit var tvPesanMasuk: TextView
    private lateinit var btnMasukUjian: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        setContentView(R.layout.activity_main)

        tvStatusKoneksi = findViewById(R.id.tvStatusKoneksi)
        btnCekKoneksi = findViewById(R.id.btnCekKoneksi)
        etKonfirmasiMasuk = findViewById(R.id.etKonfirmasiMasuk)
        tvPesanMasuk = findViewById(R.id.tvPesanMasuk)
        btnMasukUjian = findViewById(R.id.btnMasukUjian)

        perbaruiStatusInternet()

        btnCekKoneksi.setOnClickListener {
            perbaruiStatusInternet()
        }

        btnMasukUjian.setOnClickListener {
            prosesMasukUjian()
        }
    }

    override fun onResume() {
        super.onResume()
        perbaruiStatusInternet()
    }

    private fun prosesMasukUjian() {
        val ketikan = etKonfirmasiMasuk.text.toString().trim()
        if (!ketikan.equals("Masuk", ignoreCase = true)) {
            tvPesanMasuk.text = "Ketik kata \"Masuk\" terlebih dahulu dengan benar!"
            tvPesanMasuk.visibility = View.VISIBLE
            etKonfirmasiMasuk.requestFocus()
            return
        }

        if (!cekInternetAktif()) {
            tvPesanMasuk.text = "Tidak ada koneksi internet! Hubungkan WiFi atau Data Seluler terlebih dahulu."
            tvPesanMasuk.visibility = View.VISIBLE
            perbaruiStatusInternet()
            return
        }

        tvPesanMasuk.visibility = View.GONE
        etKonfirmasiMasuk.setText("")

        val intent = Intent(this, ExamActivity::class.java)
        startActivity(intent)
    }

    private fun perbaruiStatusInternet() {
        if (cekInternetAktif()) {
            tvStatusKoneksi.text = "Status: Terhubung ke Internet (Siap Ujian)"
            tvStatusKoneksi.setTextColor(ContextCompat.getColor(this, R.color.accent_green))
        } else {
            tvStatusKoneksi.text = "Status: Tidak Ada Koneksi Internet!"
            tvStatusKoneksi.setTextColor(ContextCompat.getColor(this, R.color.danger_red))
        }
    }

    private fun cekInternetAktif(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            val info = cm.activeNetworkInfo ?: return false
            @Suppress("DEPRECATION")
            return info.isConnected
        }
    }
}
