package com.umran.libraryapp

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "library.db"
        private const val DATABASE_VERSION = 6

        // Tabel Buku
        const val TABLE_BUKU = "buku"
        const val COLUMN_ID = "id"
        const val COLUMN_JUDUL = "judul"
        const val COLUMN_PENGARANG = "pengarang"
        const val COLUMN_ISBN = "isbn"
        const val COLUMN_TAHUN = "tahun"
        const val COLUMN_STOK = "stok"

        // Tabel Anggota
        const val TABLE_ANGGOTA = "anggota"
        const val COLUMN_NAMA = "nama"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_NO_HP = "no_hp"
        const val COLUMN_TGL_DAFTAR = "tgl_daftar"

        // Tabel Peminjaman
        const val TABLE_PEMINJAMAN = "peminjaman"
        const val COLUMN_BUKU_ID = "buku_id"
        const val COLUMN_ANGGOTA_ID = "anggota_id"
        const val COLUMN_TGL_PINJAM = "tgl_pinjam"
        const val COLUMN_TGL_KEMBALI = "tgl_kembali"
        const val COLUMN_STATUS = "status"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        val createBukuTable = ("CREATE TABLE $TABLE_BUKU (" +
                "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COLUMN_JUDUL TEXT NOT NULL," +
                "$COLUMN_PENGARANG TEXT NOT NULL," +
                "$COLUMN_ISBN TEXT UNIQUE," +
                "$COLUMN_TAHUN INTEGER," +
                "$COLUMN_STOK INTEGER DEFAULT 1)")

        val createAnggotaTable = ("CREATE TABLE $TABLE_ANGGOTA (" +
                "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COLUMN_NAMA TEXT NOT NULL," +
                "$COLUMN_EMAIL TEXT UNIQUE NOT NULL," +
                "$COLUMN_NO_HP TEXT," +
                "$COLUMN_TGL_DAFTAR TEXT DEFAULT (date('now')))")

        val createPeminjamanTable = ("CREATE TABLE $TABLE_PEMINJAMAN (" +
                "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COLUMN_BUKU_ID INTEGER NOT NULL," +
                "$COLUMN_ANGGOTA_ID INTEGER NOT NULL," +
                "$COLUMN_TGL_PINJAM TEXT DEFAULT (date('now'))," +
                "$COLUMN_TGL_KEMBALI TEXT," +
                "$COLUMN_STATUS TEXT DEFAULT 'dipinjam'," +
                "FOREIGN KEY($COLUMN_BUKU_ID) REFERENCES $TABLE_BUKU($COLUMN_ID)," +
                "FOREIGN KEY($COLUMN_ANGGOTA_ID) REFERENCES $TABLE_ANGGOTA($COLUMN_ID))")

        db?.execSQL(createBukuTable)
        db?.execSQL(createAnggotaTable)
        db?.execSQL(createPeminjamanTable)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_PEMINJAMAN")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_BUKU")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_ANGGOTA")
        onCreate(db)
    }

    // --- CRUD BUKU ---
    fun addBuku(judul: String, pengarang: String, isbn: String, tahun: Int, stok: Int): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_JUDUL, judul)
            put(COLUMN_PENGARANG, pengarang)
            put(COLUMN_ISBN, isbn)
            put(COLUMN_TAHUN, tahun)
            put(COLUMN_STOK, stok)
        }
        return db.insert(TABLE_BUKU, null, values)
    }

    fun updateBuku(id: Int, judul: String, pengarang: String, tahun: Int, stok: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_JUDUL, judul)
            put(COLUMN_PENGARANG, pengarang)
            put(COLUMN_TAHUN, tahun)
            put(COLUMN_STOK, stok)
        }
        return db.update(TABLE_BUKU, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun deleteBuku(id: Int): Int {
        val db = this.writableDatabase
        return db.delete(TABLE_BUKU, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun getAllBuku(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT * FROM $TABLE_BUKU", null)
    }

    // --- CRUD ANGGOTA ---
    fun addAnggota(nama: String, email: String, noHp: String): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NAMA, nama)
            put(COLUMN_EMAIL, email)
            put(COLUMN_NO_HP, noHp)
        }
        return db.insert(TABLE_ANGGOTA, null, values)
    }

    fun updateAnggota(id: Int, nama: String, email: String, noHp: String): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NAMA, nama)
            put(COLUMN_EMAIL, email)
            put(COLUMN_NO_HP, noHp)
        }
        return db.update(TABLE_ANGGOTA, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun getAllAnggota(): Cursor {
        val db = this.readableDatabase
        return db.rawQuery("SELECT * FROM $TABLE_ANGGOTA", null)
    }

    // --- IMPLEMENTASI TRANSAKSI DATABASE (SESUAI PERMINTAAN) ---
    fun prosesPeminjaman(bukuId: Int, anggotaId: Int): Boolean {
        val db = this.writableDatabase
        db.beginTransaction() // Mulai transaksi
        return try {
            // Step 1: Insert peminjaman
            val values = ContentValues().apply {
                put(COLUMN_BUKU_ID, bukuId)
                put(COLUMN_ANGGOTA_ID, anggotaId)
            }
            val peminjamanId = db.insert(TABLE_PEMINJAMAN, null, values)
            if (peminjamanId == -1L) throw Exception("Gagal insert peminjaman")

            // Step 2: Kurangi stok buku
            // Menggunakan execSQL sesuai contoh user, namun dengan parameter binding yang aman
            db.execSQL(
                "UPDATE $TABLE_BUKU SET $COLUMN_STOK = $COLUMN_STOK - 1 WHERE $COLUMN_ID = ? AND $COLUMN_STOK > 0",
                arrayOf(bukuId)
            )

            db.setTransactionSuccessful() // Commit jika semua berhasil
            true
        } catch (e: Exception) {
            false // Rollback otomatis jika setTransactionSuccessful tidak dipanggil
        } finally {
            db.endTransaction()
            // db.close() // Dihindari menutup manual jika masih ada proses lain di MainActivity
        }
    }

    // Alias untuk kecocokan dengan kode MainActivity sebelumnya
    fun addPeminjaman(bukuId: Int, anggotaId: Int): Long {
        return if (prosesPeminjaman(bukuId, anggotaId)) 1L else -1L
    }

    fun kembalikanBuku(peminjamanId: Int): Int {
        val db = this.writableDatabase
        val cursor = db.rawQuery("SELECT $COLUMN_BUKU_ID, $COLUMN_STATUS FROM $TABLE_PEMINJAMAN WHERE $COLUMN_ID = $peminjamanId", null)
        var bukuId = -1
        var status = ""
        if (cursor.moveToFirst()) {
            bukuId = cursor.getInt(0)
            status = cursor.getString(1)
        }
        cursor.close()

        if (bukuId == -1) return 0
        if (status == "kembali") return -1

        db.beginTransaction()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val values = ContentValues().apply {
                put(COLUMN_TGL_KEMBALI, sdf.format(Date()))
                put(COLUMN_STATUS, "kembali")
            }
            val rows = db.update(TABLE_PEMINJAMAN, values, "$COLUMN_ID = ?", arrayOf(peminjamanId.toString()))
            if (rows > 0) {
                db.execSQL("UPDATE $TABLE_BUKU SET $COLUMN_STOK = $COLUMN_STOK + 1 WHERE $COLUMN_ID = $bukuId")
                db.setTransactionSuccessful()
            }
            return rows
        } finally {
            db.endTransaction()
        }
    }

    // --- QUERY PENTING ---
    fun getQueryAktif(): Cursor {
        val db = this.readableDatabase
        val query = """
            SELECT p.id, b.judul, b.pengarang, a.nama, a.email,
                   p.tgl_pinjam,
                   julianday('now') - julianday(p.tgl_pinjam) AS hari_pinjam
            FROM peminjaman p
            INNER JOIN buku b ON p.buku_id = b.id
            INNER JOIN anggota a ON p.anggota_id = a.id
            WHERE p.status = 'dipinjam'
            ORDER BY p.tgl_pinjam ASC
        """.trimIndent()
        return db.rawQuery(query, null)
    }

    fun getQueryStats(): Cursor {
        val db = this.readableDatabase
        val query = """
            SELECT
                (SELECT COUNT(*) FROM buku)                                     AS total_buku,
                (SELECT COUNT(*) FROM anggota)                                  AS total_anggota,
                (SELECT COUNT(*) FROM peminjaman WHERE status='dipinjam')       AS sedang_pinjam,
                (SELECT SUM(stok) FROM buku)                                    AS total_stok
        """.trimIndent()
        return db.rawQuery(query, null)
    }

    fun getQueryPopuler(): Cursor {
        val db = this.readableDatabase
        val query = """
            SELECT b.judul, b.pengarang, COUNT(p.id) AS frekuensi
            FROM buku b
            LEFT JOIN peminjaman p ON b.id = p.buku_id
            GROUP BY b.id
            ORDER BY frekuensi DESC
            LIMIT 5
        """.trimIndent()
        return db.rawQuery(query, null)
    }
}
