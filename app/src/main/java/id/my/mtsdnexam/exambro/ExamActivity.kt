package id.my.mtsdnexam.exambro

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class ExamActivity : AppCompatActivity() {

    private lateinit var webViewExam: WebView
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var progressWeb: ProgressBar
    private lateinit var btnRefreshWeb: Button
    private lateinit var btnKeluarUjian: Button
    private lateinit var tvLockIndicator: TextView
    private lateinit var overlayPelanggaranFokus: LinearLayout
    private lateinit var tvPesanPelanggaranApk: TextView
    private lateinit var btnKembaliFokus: Button

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private var sedangDialogInternal = false
    private var sedangProsesKeluarResmi = false
    private var abaikanFokusSampai = 0L
    private var timerPelanggaranApk: CountDownTimer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val examUrl by lazy { getString(R.string.exam_url) }
    private val logoutUrl by lazy { getString(R.string.logout_url) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Blokir Screenshot, Rekam Layar, & Share Screen + Jaga layar tetap menyala
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_exam)

        webViewExam = findViewById(R.id.webViewExam)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        progressWeb = findViewById(R.id.progressWeb)
        btnRefreshWeb = findViewById(R.id.btnRefreshWeb)
        btnKeluarUjian = findViewById(R.id.btnKeluarUjian)
        tvLockIndicator = findViewById(R.id.tvLockIndicator)
        overlayPelanggaranFokus = findViewById(R.id.overlayPelanggaranFokus)
        tvPesanPelanggaranApk = findViewById(R.id.tvPesanPelanggaranApk)
        btnKembaliFokus = findViewById(R.id.btnKembaliFokus)

        aktifkanLayarPenuhImmersive()
        konfigurasiWebView()

        btnRefreshWeb.setOnClickListener {
            aktifkanLayarPenuhImmersive()
            webViewExam.reload()
        }

        btnKeluarUjian.setOnClickListener {
            tampilkanDialogKeluar()
        }

        btnKembaliFokus.setOnClickListener {
            batalkanHitungMundurPelanggaran()
            aktifkanLayarPenuhImmersive()
            cobaAktifkanScreenPinning()
        }

        // Blokir tombol Back HP agar wajib mengetik "Selesai"
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    // Biarkan tetap fullscreen selama ujian, arahkan ke konfirmasi keluar jika ingin keluar
                    tampilkanDialogKeluar()
                } else {
                    tampilkanDialogKeluar()
                }
            }
        })

        // Muat halaman login siswa
        webViewExam.loadUrl(examUrl)

        // Aktifkan penguncian aplikasi (Screen Pinning / Lock Task Mode)
        mainHandler.postDelayed({
            cobaAktifkanScreenPinning()
        }, 500)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun konfigurasiWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webViewExam, true)

        // Blokir klik tahan (Copy-Paste soal)
        webViewExam.isLongClickable = false
        webViewExam.setOnLongClickListener { true }
        webViewExam.isHapticFeedbackEnabled = false

        webViewExam.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = "$userAgentString ExambroMTSDN/1.0"
        }

        webViewExam.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUri: Uri = request?.url ?: return false
                val host = (targetUri.host ?: "").lowercase()

                // Hanya izinkan domain resmi sekolah (blokir buka Google / WA / link luar)
                if (host.endsWith("mtsdnexam.my.id")) {
                    return false
                }
                Toast.makeText(
                    this@ExamActivity,
                    "Akses ke situs luar diblokir selama ujian!",
                    Toast.LENGTH_SHORT
                ).show()
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressWeb.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressWeb.visibility = View.GONE
                CookieManager.getInstance().flush()
            }
        }

        webViewExam.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressWeb.progress = newProgress
                if (newProgress >= 100) {
                    progressWeb.visibility = View.GONE
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                fullscreenContainer.addView(
                    view,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
                fullscreenContainer.visibility = View.VISIBLE
                aktifkanLayarPenuhImmersive()
            }

            override fun onHideCustomView() {
                val view = customView ?: return
                fullscreenContainer.visibility = View.GONE
                fullscreenContainer.removeView(view)
                customView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                aktifkanLayarPenuhImmersive()
            }

            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                sedangDialogInternal = true
                AlertDialog.Builder(this@ExamActivity)
                    .setTitle("Informasi Ujian")
                    .setMessage(message ?: "")
                    .setCancelable(false)
                    .setPositiveButton("Oke") { _, _ ->
                        sedangDialogInternal = false
                        result?.confirm()
                        aktifkanLayarPenuhImmersive()
                    }
                    .show()
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                sedangDialogInternal = true
                AlertDialog.Builder(this@ExamActivity)
                    .setTitle("Konfirmasi")
                    .setMessage(message ?: "")
                    .setCancelable(false)
                    .setPositiveButton("Ya") { _, _ ->
                        sedangDialogInternal = false
                        result?.confirm()
                        aktifkanLayarPenuhImmersive()
                    }
                    .setNegativeButton("Batal") { _, _ ->
                        sedangDialogInternal = false
                        result?.cancel()
                        aktifkanLayarPenuhImmersive()
                    }
                    .show()
                return true
            }
        }
    }

    private fun tampilkanDialogKeluar() {
        sedangDialogInternal = true
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_exit_exam, null)
        val etKonfirmasiSelesai = dialogView.findViewById<EditText>(R.id.etKonfirmasiSelesai)
        val tvErrorSelesai = dialogView.findViewById<TextView>(R.id.tvErrorSelesai)
        val btnBatalKeluar = dialogView.findViewById<Button>(R.id.btnBatalKeluar)
        val btnKonfirmasiKeluar = dialogView.findViewById<Button>(R.id.btnKonfirmasiKeluar)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnBatalKeluar.setOnClickListener {
            sedangDialogInternal = false
            dialog.dismiss()
            aktifkanLayarPenuhImmersive()
        }

        btnKonfirmasiKeluar.setOnClickListener {
            val ketikan = etKonfirmasiSelesai.text.toString().trim()
            if (!ketikan.equals("Selesai", ignoreCase = true)) {
                tvErrorSelesai.visibility = View.VISIBLE
                etKonfirmasiSelesai.requestFocus()
                return@setOnClickListener
            }

            tvErrorSelesai.visibility = View.GONE
            sedangProsesKeluarResmi = true
            dialog.dismiss()
            keluarResmiDariUjian()
        }

        dialog.show()
    }

    private fun keluarResmiDariUjian() {
        batalkanHitungMundurPelanggaran()
        try {
            stopLockTask()
        } catch (_: Exception) {
        }

        // Panggil logout.php agar sesi siswa ditutup rapi, lalu kembali ke halaman depan APK
        webViewExam.loadUrl(logoutUrl)
        mainHandler.postDelayed({
            CookieManager.getInstance().flush()
            finish()
        }, 600)
    }

    private fun cobaAktifkanScreenPinning() {
        if (sedangProsesKeluarResmi) return
        try {
            if (!sedangTerkunciPin()) {
                abaikanFokusSampai = System.currentTimeMillis() + 3500L
                startLockTask()
            }
            perbaruiIndikatorKunci()
        } catch (_: Exception) {
        }
    }

    private fun sedangTerkunciPin(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
        } else {
            @Suppress("DEPRECATION")
            am.isInLockTaskMode
        }
    }

    private fun perbaruiIndikatorKunci() {
        if (sedangTerkunciPin()) {
            tvLockIndicator.text = "CBT MTSDN • Layar Terkunci Penuh"
        } else {
            tvLockIndicator.text = "CBT MTSDN • Anti-Curang Aktif"
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (sedangProsesKeluarResmi) return

        if (hasFocus) {
            aktifkanLayarPenuhImmersive()
            perbaruiIndikatorKunci()
            batalkanHitungMundurPelanggaran()
        } else {
            if (sedangDialogInternal) return
            if (System.currentTimeMillis() < abaikanFokusSampai) return
            // Tunggu 400ms untuk mengabaikan popup autofill sesaat, lalu cek apakah fokus benar-benar hilang saat ujian berlangsung
            mainHandler.postDelayed({
                if (!hasWindowFocus() && !sedangProsesKeluarResmi && !sedangDialogInternal) {
                    val urlSekarang = webViewExam.url ?: ""
                    if (urlSekarang.contains("testongoing", ignoreCase = true)) {
                        mulaiHitungMundurPelanggaranApk(
                            "Terdeteksi membuka Jendela Mengambang (Floating Window), Panel Notifikasi, atau keluar dari fokus layar ujian!"
                        )
                    }
                }
            }, 400)
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode && !sedangProsesKeluarResmi) {
            mulaiHitungMundurPelanggaranApk(
                "Mode Belah Layar (Split Screen) / Multi-Window dilarang keras selama ujian!"
            )
        }
    }

    override fun onPause() {
        super.onPause()
        if (!sedangProsesKeluarResmi && !sedangDialogInternal && System.currentTimeMillis() >= abaikanFokusSampai) {
            val urlSekarang = webViewExam.url ?: ""
            if (urlSekarang.contains("testongoing", ignoreCase = true)) {
                mulaiHitungMundurPelanggaranApk(
                    "Anda meninggalkan layar aplikasi ujian!"
                )
            }
        }
    }

    private fun mulaiHitungMundurPelanggaranApk(alasan: String) {
        if (timerPelanggaranApk != null || sedangProsesKeluarResmi) return

        val urlAktif = webViewExam.url ?: ""
        // Hanya kunci ke /jadwal jika siswa sudah masuk halaman pengerjaan soal (testongoing)
        val sedangMengerjakanSoal = urlAktif.contains("testongoing", ignoreCase = true)

        overlayPelanggaranFokus.visibility = View.VISIBLE
        timerPelanggaranApk = object : CountDownTimer(8000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val detik = (millisUntilFinished / 1000) + 1
                tvPesanPelanggaranApk.text =
                    "$alasan\n\nSegera tutup aplikasi lain dalam $detik detik atau sesi ujian Anda akan dikunci (Minta Reset)!"
            }

            override fun onFinish() {
                timerPelanggaranApk = null
                if (sedangMengerjakanSoal) {
                    // Lempar ke halaman jadwal agar status ujian terkunci menjadi "Minta Reset"
                    webViewExam.evaluateJavascript(
                        "if (typeof kunciKeMintaReset === 'function') { kunciKeMintaReset('Pelanggaran Floating Window / Keluar APK'); } else { window.location.href = 'https://laman.mtsdnexam.my.id/jadwal'; }",
                        null
                    )
                }
                tvPesanPelanggaranApk.text =
                    "Waktu peringatan habis! Sesi ujian telah dikunci (Silakan lapor ke Pengawas untuk Reset Login)."
            }
        }.start()
    }

    private fun batalkanHitungMundurPelanggaran() {
        timerPelanggaranApk?.cancel()
        timerPelanggaranApk = null
        overlayPelanggaranFokus.visibility = View.GONE
    }

    private fun aktifkanLayarPenuhImmersive() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onDestroy() {
        batalkanHitungMundurPelanggaran()
        webViewExam.stopLoading()
        webViewExam.destroy()
        super.onDestroy()
    }
}
