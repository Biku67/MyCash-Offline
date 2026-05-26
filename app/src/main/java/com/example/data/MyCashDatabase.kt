package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. Entity: Student
@Entity(tableName = "students")
data class Student(
    @PrimaryKey val nis: String,
    val name: String,
    val className: String,
    val totalPaid: Double = 0.0,
    val outstandingDebt: Double = 0.0,
    val status: String = "Belum Bayar",
    val phone: String = "",
    val qrCode: String = "",
    val isPendingSync: Boolean = false
)

// 2. Entity: TransactionRecord (Class cash flows)
@Entity(tableName = "transactions")
data class TransactionRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "MASUK" or "KELUAR"
    val title: String,
    val amount: Double,
    val timestamp: Long,
    val recordedBy: String = "Bendahara",
    val description: String = "",
    val imagePath: String? = null,
    val isPendingSync: Boolean = false
)

// 3. Entity: MonthlyDues (Track per-month dues for students)
@Entity(tableName = "monthly_dues")
data class MonthlyDues(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentNis: String,
    val monthName: String,
    val amountDue: Double,
    val amountPaid: Double,
    val status: String, // "Lunas", "Sebagian", "Belum Bayar"
    val datePaid: Long = 0L,
    val isPendingSync: Boolean = false
)

// 4. DAOs
@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudentsFlow(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE nis = :nis LIMIT 1")
    suspend fun getStudentByNis(nis: String): Student?

    @Query("SELECT * FROM students WHERE qrCode = :qrCode LIMIT 1")
    suspend fun getStudentByQrCode(qrCode: String): Student?

    @Query("SELECT * FROM students WHERE isPendingSync = 1")
    suspend fun getPendingStudents(): List<Student>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<Student>)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("DELETE FROM students")
    suspend fun clearAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionRecord>>

    @Query("SELECT * FROM transactions WHERE isPendingSync = 1")
    suspend fun getPendingTransactions(): List<TransactionRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionRecord)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface MonthlyDuesDao {
    @Query("SELECT * FROM monthly_dues WHERE studentNis = :studentNis")
    fun getDuesForStudentFlow(studentNis: String): Flow<List<MonthlyDues>>

    @Query("SELECT * FROM monthly_dues WHERE studentNis = :studentNis")
    suspend fun getDuesForStudent(studentNis: String): List<MonthlyDues>

    @Query("SELECT * FROM monthly_dues WHERE isPendingSync = 1")
    suspend fun getPendingDues(): List<MonthlyDues>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonthlyDues(dues: List<MonthlyDues>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSingleDues(dues: MonthlyDues)

    @Update
    suspend fun updateMonthlyDues(dues: MonthlyDues)

    @Query("DELETE FROM monthly_dues")
    suspend fun clearAll()
}

// 5. Database Class
@Database(
    entities = [Student::class, TransactionRecord::class, MonthlyDues::class],
    version = 2,
    exportSchema = false
)
abstract class MyCashDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun transactionDao(): TransactionDao
    abstract fun monthlyDuesDao(): MonthlyDuesDao
}
