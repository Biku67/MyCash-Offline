package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class PortalRole {
    LOGIN,
    SISWA,
    BENDAHARA
}

class MyCashViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MyCashRepository by lazy {
        MyCashRepository(application)
    }

    // Portal Roles and Session states
    private val _currentRole = MutableStateFlow(PortalRole.LOGIN)
    val currentRole: StateFlow<PortalRole> = _currentRole.asStateFlow()

    // Connection and Synchronization states
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(application)
    }

    private val _loggedInNis = MutableStateFlow<String?>(null)
    val loggedInNis: StateFlow<String?> = _loggedInNis.asStateFlow()

    private val _selectedStudentForDues = MutableStateFlow<Student?>(null)
    val selectedStudentForDues: StateFlow<Student?> = _selectedStudentForDues.asStateFlow()

    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText.asStateFlow()

    private val _filterCategory = MutableStateFlow("SEMUA") // SEMUA, MASUK, KELUAR
    val filterCategory: StateFlow<String> = _filterCategory.asStateFlow()

    // Notification State for modern premium feedback overlay
    private val _toastNotification = MutableStateFlow<String?>(null)
    val toastNotification: StateFlow<String?> = _toastNotification.asStateFlow()

    // Biometrics indicator
    private val _biometricEnabled = MutableStateFlow(true)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    // Flow listings
    val students: StateFlow<List<Student>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionRecord>> = repository.allTransactions
        .combine(_filterCategory) { list, filter ->
            when (filter) {
                "MASUK" -> list.filter { it.type == "MASUK" }
                "KELUAR" -> list.filter { it.type == "KELUAR" }
                else -> list
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Logged in student profile derived state
    val loggedInStudent: StateFlow<Student?> = _loggedInNis
        .flatMapLatest { nis ->
            if (nis == null) flowOf(null)
            else repository.allStudents.map { list -> list.find { it.nis == nis } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Logged in student individual monthly dues breakdown
    val loggedInStudentDues: StateFlow<List<MonthlyDues>> = _loggedInNis
        .flatMapLatest { nis ->
            if (nis == null) flowOf(emptyList())
            else repository.getDuesForStudentFlow(nis)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Individual Dues breakdown for detail dialog in Bendahara
    val selectedStudentDues: StateFlow<List<MonthlyDues>> = _selectedStudentForDues
        .flatMapLatest { student ->
            if (student == null) flowOf(emptyList())
            else repository.getDuesForStudentFlow(student.nis)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Automatically seed mock profiles if DB is empty
        viewModelScope.launch {
            repository.allStudents.firstOrNull()?.let {
                if (it.isEmpty()) {
                    repository.seedDatabase()
                    showNotification("Database di-seed dengan data awal MyCash!")
                }
            } ?: run {
                repository.seedDatabase()
                showNotification("Database di-seed dengan data awal MyCash!")
            }
            refreshPendingCount()
        }
    }

    // Notification controller
    fun showNotification(message: String) {
        _toastNotification.value = message
    }

    fun dismissNotification() {
        _toastNotification.value = null
    }

    // Authentication Actions
    fun toggleBiometrics() {
        _biometricEnabled.value = !_biometricEnabled.value
        showNotification(
            if (_biometricEnabled.value) "Login Sidik Jari/FaceID Aktif"
            else "Login Biometrik Nonaktif"
        )
    }

    fun loginAsSiswaWithBiometric() {
        viewModelScope.launch {
            val list = students.value
            if (list.isNotEmpty()) {
                val candidate = list.first() // Pick first student for fast convenience
                _loggedInNis.value = candidate.nis
                _currentRole.value = PortalRole.SISWA
                showNotification("Berhasil masuk sebagai ${candidate.name} (Biometrik)")
            } else {
                showNotification("Gagal login: Data siswa kosong")
            }
        }
    }

    fun loginAsSiswa(nis: String): Boolean {
        val student = students.value.find { it.nis == nis }
        return if (student != null) {
            _loggedInNis.value = nis
            _currentRole.value = PortalRole.SISWA
            showNotification("Selamat datang, ${student.name}!")
            true
        } else {
            showNotification("NIS tidak terdaftar! Cari NIS di bawah.")
            false
        }
    }

    fun loginAsBendahara(): Boolean {
        _currentRole.value = PortalRole.BENDAHARA
        _loggedInNis.value = null
        showNotification("Portal Bendahara Aktif!")
        return true
    }

    fun logout() {
        _currentRole.value = PortalRole.LOGIN
        _loggedInNis.value = null
        _selectedStudentForDues.value = null
        showNotification("Anda telah keluar dari aplikasi")
    }

    // Student Selection for Dues Drilldown
    fun selectStudentForDues(student: Student?) {
        _selectedStudentForDues.value = student
    }

    fun setSearchQuery(query: String) {
        _searchText.value = query
    }

    fun setFilterCategory(category: String) {
        _filterCategory.value = category
    }

    fun refreshPendingCount() {
        viewModelScope.launch {
            _pendingSyncCount.value = repository.getPendingSyncCount()
        }
    }

    fun setOnlineStatus(online: Boolean) {
        _isOnline.value = online
        if (online) {
            showNotification("Koneksi Tersambung! Ketuk 'Sinkronkan' jika ada data tertunda.")
        } else {
            showNotification("Aplikasi Masuk Mode Offline. Semua transaksi disimpan secara lokal.")
        }
    }

    fun synchronizeData() {
        if (!_isOnline.value) {
            showNotification("Gagal: Hubungkan koneksi internet terlebih dahulu untuk sinkronisasi!")
            return
        }
        viewModelScope.launch {
            val count = repository.getPendingSyncCount()
            if (count == 0) {
                showNotification("Semua data lokal sudah tersinkronisasi!")
                return@launch
            }

            _isSyncing.value = true
            showNotification("Sedang mensinkronkan $count data lokal ke Cloud Server...")
            
            // Simulate network delay
            delay(2000)

            repository.clearPendingSync()
            _isSyncing.value = false
            refreshPendingCount()

            // Trigger system notification
            notificationHelper.notifySyncCompleted(count)
            showNotification("Sinkronisasi Selesai! $count data berhasil diunggah.")
        }
    }

    fun triggerRecommendation() {
        val tips = listOf(
            "Rekomendasi Kas: Jaga kestabilan kas kelas dengan mencicil iuran lebih awal!",
            "Tips Hemat: Belilah sapu secara grosir untuk menghemat pengeluaran kas kelas.",
            "Rekomendasi: Ingatkan siswa yang memiliki tagihan di atas Rp 40.000 untuk mencicil iuran.",
            "Visual Kas: Arus Kas keluar bulan ini terkendali lancar. Pertahankan efisiensi keuangan!",
            "Tips Transparansi: Bagikan laporan kas bentuk tabel ke grup WA orang tua agar transparan."
        )
        val selectedTip = tips.random()
        notificationHelper.notifyRecommendation(selectedTip)
        showNotification("Tips rekomendasi dikirim ke notifikasi HP Anda!")
    }

    fun sendDuesReminder() {
        val list = students.value
        val unpaidStudent = list.firstOrNull { it.outstandingDebt > 0 }
        if (unpaidStudent != null) {
            notificationHelper.fireNotification(
                title = "🚨 Tagihan Belum Lunas",
                message = "Pengingat: ${unpaidStudent.name} memiliki tunggakan iuran sebesar Rp ${String.format("%,.0f", unpaidStudent.outstandingDebt)}.",
                notificationId = 1009
            )
            showNotification("Pengingat tagihan dikirim ke HP ${unpaidStudent.name}!")
        } else {
            showNotification("Semua siswa sudah melunasi iuran!")
        }
    }

    // Financial actions
    fun payStudentDues(studentNis: String, monthName: String, amount: Double, collectorName: String = "Bendahara Utama") {
        viewModelScope.launch {
            val pending = !_isOnline.value
            val success = repository.payDues(studentNis, monthName, amount, collectorName, isPendingSync = pending)
            if (success) {
                val studentName = repository.getStudentByNis(studentNis)?.name ?: "Siswa"
                val locationMsg = if (pending) " (Tersimpan Lokal)" else ""
                showNotification("Berhasil mencatat iuran $monthName sebesar Rp ${String.format("%,.0f", amount)}$locationMsg")
                
                // Fire system push notification
                notificationHelper.notifyPaymentReceived(studentName, monthName, amount)

                // Update selected student state if currently open to refresh detail dialog
                val updatedStudent = repository.getStudentByNis(studentNis)
                if (_selectedStudentForDues.value?.nis == studentNis) {
                    _selectedStudentForDues.value = updatedStudent
                }
                refreshPendingCount()
            } else {
                showNotification("Gagal memproses pembayaran iuran")
            }
        }
    }

    fun addExpenditure(title: String, amount: Double, collectorName: String, description: String, imageSeed: String? = null) {
        viewModelScope.launch {
            val pending = !_isOnline.value
            repository.recordExpense(
                title = title,
                amount = amount,
                recordedBy = collectorName,
                description = description,
                imagePath = imageSeed,
                isPendingSync = pending
            )
            val locationMsg = if (pending) " (Tersimpan Lokal)" else ""
            showNotification("Berhasil mencatat pengeluaran kas Rp ${String.format("%,.0f", amount)}$locationMsg")
            
            // Fire system push notification
            notificationHelper.notifyNewExpense(title, amount)
            refreshPendingCount()
        }
    }

    fun addManualStudent(nis: String, name: String, phone: String) {
        viewModelScope.launch {
            val isDuplicate = repository.getStudentByNis(nis) != null
            if (isDuplicate) {
                showNotification("Gagal: NIS $nis sudah terdaftar!")
                return@launch
            }

            val pending = !_isOnline.value
            val phoneValid = if (phone.startsWith("0")) "62" + phone.substring(1) else phone
            val student = Student(
                nis = nis,
                name = name,
                className = "XI-RPL 1",
                totalPaid = 0.0,
                outstandingDebt = 120000.0, // initial target for 6 months
                status = "Belum Bayar",
                phone = phoneValid,
                qrCode = "NIS$nis",
                isPendingSync = pending
            )
            repository.insertStudent(student)

            // Seed empty dues months for the newly created student
            val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni")
            val recordDues = months.map {
                MonthlyDues(
                    studentNis = nis,
                    monthName = it,
                    amountDue = 20000.0,
                    amountPaid = 0.0,
                    status = "Belum Bayar",
                    isPendingSync = pending
                )
            }
            repository.insertMonthlyDues(recordDues)
            val locationMsg = if (pending) " (Tersimpan Lokal)" else ""
            showNotification("Berhasil mendaftarkan siswa baru: $name$locationMsg")

            // Fire system push notification
            notificationHelper.notifyNewStudentRegistered(name, nis)
            refreshPendingCount()
        }
    }

    // QR scanner scan student handler
    fun processQrCodeScan(qrCodeText: String): Student? {
        // Scans barcode like "NIS20241001"
        val cleanCode = qrCodeText.trim()
        val found = students.value.find { it.qrCode.equals(cleanCode, ignoreCase = true) || it.nis == cleanCode }
        if (found != null) {
            _selectedStudentForDues.value = found
            showNotification("QR Terbaca: ${found.name} (NIS ${found.nis})")
        } else {
            showNotification("Siswa dengan kode/NIS '$qrCodeText' tidak ditemukan!")
        }
        return found
    }

    // Force Database Reset
    fun forceResetDatabase() {
        viewModelScope.launch {
            repository.seedDatabase()
            showNotification("Database berhasil di-reset ke kondisi awal!")
        }
    }
}
