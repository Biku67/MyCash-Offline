package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.io.File

class MyCashRepository(private val context: Context) {

    private val studentsFile = File(context.filesDir, "students_data.csv")
    private val transactionsFile = File(context.filesDir, "transactions_data.csv")
    private val duesFile = File(context.filesDir, "dues_data.csv")

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val allStudents: Flow<List<Student>> = _students.asStateFlow()

    private val _transactions = MutableStateFlow<List<TransactionRecord>>(emptyList())
    val allTransactions: Flow<List<TransactionRecord>> = _transactions.asStateFlow()

    private val _dues = MutableStateFlow<List<MonthlyDues>>(emptyList())

    init {
        loadAllData()
    }

    private fun loadAllData() {
        if (!studentsFile.exists() || !transactionsFile.exists() || !duesFile.exists()) {
            seedDatabase()
            return
        }

        try {
            // Load students
            val studentsList = mutableListOf<Student>()
            studentsFile.forEachLine { line ->
                val parts = line.split("|")
                if (parts.size >= 8) {
                    studentsList.add(
                        Student(
                            nis = parts[0],
                            name = parts[1],
                            className = parts[2],
                            totalPaid = parts[3].toDoubleOrNull() ?: 0.0,
                            outstandingDebt = parts[4].toDoubleOrNull() ?: 0.0,
                            status = parts[5],
                            phone = parts[6],
                            qrCode = parts[7],
                            isPendingSync = parts.getOrNull(8)?.toBoolean() ?: false
                        )
                    )
                }
            }
            _students.value = studentsList

            // Load transactions
            val transactionsList = mutableListOf<TransactionRecord>()
            var maxId = 0
            transactionsFile.forEachLine { line ->
                val parts = line.split("|")
                if (parts.size >= 7) {
                    val idStr = parts[0].toIntOrNull() ?: 0
                    if (idStr > maxId) maxId = idStr
                    transactionsList.add(
                        TransactionRecord(
                            id = idStr,
                            type = parts[1],
                            title = parts[2],
                            amount = parts[3].toDoubleOrNull() ?: 0.0,
                            timestamp = parts[4].toLongOrNull() ?: System.currentTimeMillis(),
                            recordedBy = parts[5],
                            description = parts[6],
                            imagePath = if (parts.getOrNull(7)?.isEmpty() == true) null else parts.getOrNull(7),
                            isPendingSync = parts.getOrNull(8)?.toBoolean() ?: false
                        )
                    )
                }
            }
            _transactions.value = transactionsList

            // Load monthly dues
            val duesList = mutableListOf<MonthlyDues>()
            duesFile.forEachLine { line ->
                val parts = line.split("|")
                if (parts.size >= 7) {
                    duesList.add(
                        MonthlyDues(
                            id = parts[0].toIntOrNull() ?: 0,
                            studentNis = parts[1],
                            monthName = parts[2],
                            amountDue = parts[3].toDoubleOrNull() ?: 0.0,
                            amountPaid = parts[4].toDoubleOrNull() ?: 0.0,
                            status = parts[5],
                            datePaid = parts[6].toLongOrNull() ?: 0L,
                            isPendingSync = parts.getOrNull(7)?.toBoolean() ?: false
                        )
                    )
                }
            }
            _dues.value = duesList

        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to seed if errors occur reading files
            seedDatabase()
        }
    }

    private fun persistData() {
        try {
            // Write Students
            studentsFile.printWriter().use { writer ->
                _students.value.forEach { s ->
                    writer.println("${s.nis}|${s.name}|${s.className}|${s.totalPaid}|${s.outstandingDebt}|${s.status}|${s.phone}|${s.qrCode}|${s.isPendingSync}")
                }
            }

            // Write Transactions
            transactionsFile.printWriter().use { writer ->
                _transactions.value.forEach { t ->
                    writer.println("${t.id}|${t.type}|${t.title}|${t.amount}|${t.timestamp}|${t.recordedBy}|${t.description}|${t.imagePath ?: ""}|${t.isPendingSync}")
                }
            }

            // Write Dues
            duesFile.printWriter().use { writer ->
                _dues.value.forEach { d ->
                    writer.println("${d.id}|${d.studentNis}|${d.monthName}|${d.amountDue}|${d.amountPaid}|${d.status}|${d.datePaid}|${d.isPendingSync}")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getDuesForStudentFlow(nis: String): Flow<List<MonthlyDues>> {
        return _dues.map { list -> list.filter { it.studentNis == nis } }
    }

    suspend fun getStudentByNis(nis: String): Student? {
        return _students.value.find { it.nis == nis }
    }

    suspend fun getStudentByQrCode(qrCode: String): Student? {
        return _students.value.find { it.qrCode == qrCode }
    }

    suspend fun insertStudent(student: Student) {
        val current = _students.value.toMutableList()
        current.removeAll { it.nis == student.nis }
        current.add(student)
        _students.value = current
        persistData()
    }

    suspend fun insertTransaction(transaction: TransactionRecord) {
        val current = _transactions.value.toMutableList()
        if (transaction.id == 0) {
            val nextId = (current.maxOfOrNull { it.id } ?: 0) + 1
            current.add(0, transaction.copy(id = nextId)) // Prepend for chronological flow
        } else {
            current.removeAll { it.id == transaction.id }
            current.add(0, transaction)
        }
        _transactions.value = current
        persistData()
    }

    suspend fun insertMonthlyDues(dues: List<MonthlyDues>) {
        val current = _dues.value.toMutableList()
        dues.forEach { d ->
            current.removeAll { it.studentNis == d.studentNis && it.monthName.equals(d.monthName, ignoreCase = true) }
            val dWithId = if (d.id == 0) d.copy(id = (current.maxOfOrNull { it.id } ?: 0) + 1) else d
            current.add(dWithId)
        }
        _dues.value = current
        persistData()
    }

    suspend fun payDues(
        studentNis: String,
        monthName: String,
        amountToPay: Double,
        recordedBy: String,
        isPendingSync: Boolean = false
    ): Boolean {
        val student = getStudentByNis(studentNis) ?: return false
        val studentDuesList = _dues.value.filter { it.studentNis == studentNis }
        val targetDues = studentDuesList.find { it.monthName.equals(monthName, ignoreCase = true) } ?: return false

        // 1. Update MonthlyDues record
        val newPaid = targetDues.amountPaid + amountToPay
        val newStatus = when {
            newPaid >= targetDues.amountDue -> "Lunas"
            newPaid > 0 -> "Sebagian"
            else -> "Belum Bayar"
        }
        val updatedDues = targetDues.copy(
            amountPaid = newPaid,
            status = newStatus,
            datePaid = System.currentTimeMillis(),
            isPendingSync = isPendingSync
        )
        
        val allDuesMutable = _dues.value.toMutableList()
        allDuesMutable.removeAll { it.id == targetDues.id && it.id != 0 }
        allDuesMutable.add(updatedDues)
        _dues.value = allDuesMutable

        // 2. Insert transaction cash entry of type MASUK
        val transaction = TransactionRecord(
            type = "MASUK",
            title = "Bayar Iuran - ${student.name} ($monthName)",
            amount = amountToPay,
            timestamp = System.currentTimeMillis(),
            recordedBy = recordedBy,
            description = "Iuran Kelas bulan $monthName atas nama ${student.name} (NIS: ${student.nis}).",
            isPendingSync = isPendingSync
        )
        insertTransaction(transaction)

        // 3. Recalculate student statistics
        val updatedDuesList = _dues.value.filter { it.studentNis == studentNis }
        val totalPaidSum = updatedDuesList.sumOf { it.amountPaid }
        val totalDueSum = updatedDuesList.sumOf { it.amountDue }
        val remainingDebt = maxOf(0.0, totalDueSum - totalPaidSum)
        val studentStatus = if (remainingDebt <= 0) "Lunas" else "Belum Bayar"

        val updatedStudent = student.copy(
            totalPaid = totalPaidSum,
            outstandingDebt = remainingDebt,
            status = studentStatus,
            isPendingSync = isPendingSync
        )
        insertStudent(updatedStudent)

        persistData()
        return true
    }

    suspend fun recordExpense(
        title: String,
        amount: Double,
        recordedBy: String,
        description: String = "",
        imagePath: String? = null,
        isPendingSync: Boolean = false
    ) {
        val transaction = TransactionRecord(
            type = "KELUAR",
            title = title,
            amount = amount,
            timestamp = System.currentTimeMillis(),
            recordedBy = recordedBy,
            description = description,
            imagePath = imagePath,
            isPendingSync = isPendingSync
        )
        insertTransaction(transaction)
    }

    suspend fun getPendingSyncCount(): Int {
        val s = _students.value.filter { it.isPendingSync }.size
        val t = _transactions.value.filter { it.isPendingSync }.size
        val d = _dues.value.filter { d -> d.isPendingSync }.size
        return s + t + d
    }

    suspend fun clearPendingSync() {
        _students.value = _students.value.map { it.copy(isPendingSync = false) }
        _transactions.value = _transactions.value.map { it.copy(isPendingSync = false) }
        _dues.value = _dues.value.map { it.copy(isPendingSync = false) }
        persistData()
    }

    fun seedDatabase() {
        val initialStudents = listOf(
            Student("20241001", "Ahmad Fauzi", "XI-RPL 1", 100000.0, 20000.0, "Belum Bayar", "6281234567801", "NIS20241001"),
            Student("20241002", "Budi Santoso", "XI-RPL 1", 120000.0, 0.0, "Lunas", "6281234567802", "NIS20241002"),
            Student("20241003", "Citra Kirana", "XI-RPL 1", 40000.0, 80000.0, "Belum Bayar", "6281234567803", "NIS20241003"),
            Student("20241004", "Dewi Lestari", "XI-RPL 1", 120000.0, 0.0, "Lunas", "6281234567804", "NIS20241004"),
            Student("20241005", "Eko Prasetio", "XI-RPL 1", 80000.0, 40000.0, "Belum Bayar", "6281234567805", "NIS20241005"),
            Student("20241006", "Fitriani", "XI-RPL 1", 0.0, 120000.0, "Belum Bayar", "6281234567806", "NIS20241006"),
            Student("20241007", "Gerry Mahesa", "XI-RPL 1", 120000.0, 0.0, "Lunas", "6281234567807", "NIS20241007")
        )
        _students.value = initialStudents

        val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni")
        val duesList = mutableListOf<MonthlyDues>()
        var dueId = 1

        for (student in initialStudents) {
            var remainingPaid = student.totalPaid
            for (month in months) {
                val dueForMonth = 20000.0
                val paidForMonth = if (remainingPaid >= dueForMonth) {
                    remainingPaid -= dueForMonth
                    dueForMonth
                } else if (remainingPaid > 0) {
                    val p = remainingPaid
                    remainingPaid = 0.0
                    p
                } else {
                    0.0
                }

                val status = when {
                    paidForMonth >= dueForMonth -> "Lunas"
                    paidForMonth > 0 -> "Sebagian"
                    else -> "Belum Bayar"
                }

                duesList.add(
                    MonthlyDues(
                        id = dueId++,
                        studentNis = student.nis,
                        monthName = month,
                        amountDue = dueForMonth,
                        amountPaid = paidForMonth,
                        status = status,
                        datePaid = if (paidForMonth > 0) System.currentTimeMillis() - (86400000L * 5) else 0L
                    )
                )
            }
        }
        _dues.value = duesList

        val expenditures = listOf(
            TransactionRecord(
                id = 1,
                type = "KELUAR",
                title = "Pembelian Sapu & Pel Kelas",
                amount = 45000.0,
                timestamp = System.currentTimeMillis() - (86400000L * 10),
                recordedBy = "Zara (Bendahara 1)",
                description = "Membeli perlengkapan kebersihan kelas baru di Toko Sejahtera."
            ),
            TransactionRecord(
                id = 2,
                type = "KELUAR",
                title = "Spidol Whiteboard & Penghapus",
                amount = 25000.0,
                timestamp = System.currentTimeMillis() - (86400000L * 7),
                recordedBy = "Zara (Bendahara 1)",
                description = "Membeli 4 buah spidol warna hitam dan biru, serta 1 buah penghapus whiteboard kayu."
            ),
            TransactionRecord(
                id = 3,
                type = "KELUAR",
                title = "Print Fotocopy Absensi & Lembar Kas",
                amount = 15000.0,
                timestamp = System.currentTimeMillis() - (86400000L * 2),
                recordedBy = "Zara (Bendahara 1)",
                description = "Biaya fotocopy lembar absensi bulanan dan tabel iuran manual untuk laporan mading kelas."
            ),
            TransactionRecord(
                id = 4,
                type = "MASUK",
                title = "Iuran Kas Januari - Ahmad Fauzi",
                amount = 20000.0,
                timestamp = System.currentTimeMillis() - (86400000L * 5),
                recordedBy = "Zara (Bendahara 1)",
                description = "Pembayaran manual iuran kas bulan Januari."
            ),
            TransactionRecord(
                id = 5,
                type = "MASUK",
                title = "Iuran Kas Februari - Ahmad Fauzi",
                amount = 20000.0,
                timestamp = System.currentTimeMillis() - (86400000L * 5),
                recordedBy = "Zara (Bendahara 1)",
                description = "Pembayaran manual iuran kas bulan Februari."
            )
        )
        _transactions.value = expenditures

        persistData()
    }
}
