package com.umran.libraryapp

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        // Bind Views
        val tvStats = findViewById<TextView>(R.id.tvStats)
        val tvDisplay = findViewById<TextView>(R.id.tvDisplay)

        // Buku Views
        val etBookId = findViewById<EditText>(R.id.etBookId)
        val etBookTitle = findViewById<EditText>(R.id.etBookTitle)
        val etBookAuthor = findViewById<EditText>(R.id.etBookAuthor)
        val btnAddBook = findViewById<Button>(R.id.btnAddBook)
        val btnUpdateBook = findViewById<Button>(R.id.btnUpdateBook)
        val btnDeleteBook = findViewById<Button>(R.id.btnDeleteBook)

        // Anggota Views
        val etMemberId = findViewById<EditText>(R.id.etMemberId)
        val etMemberName = findViewById<EditText>(R.id.etMemberName)
        val btnAddMember = findViewById<Button>(R.id.btnAddMember)
        val btnUpdateMember = findViewById<Button>(R.id.btnUpdateMember)

        // Transaksi Views
        val etBorrowBookId = findViewById<EditText>(R.id.etBorrowBookId)
        val etBorrowMemberId = findViewById<EditText>(R.id.etBorrowMemberId)
        val btnBorrow = findViewById<Button>(R.id.btnBorrow)

        val etReturnBorrowId = findViewById<EditText>(R.id.etReturnBorrowId)
        val btnReturn = findViewById<Button>(R.id.btnReturn)

        val btnShowData = findViewById<Button>(R.id.btnShowData)

        // --- LOGIKA BUKU ---
        btnAddBook.setOnClickListener {
            val judul = etBookTitle.text.toString()
            val pengarang = etBookAuthor.text.toString()
            if (judul.isNotEmpty()) {
                val id = dbHelper.addBuku(judul, pengarang, "ISBN-${System.currentTimeMillis()}", 2024, 5)
                Toast.makeText(this, "Buku ditambah (ID: $id)", Toast.LENGTH_SHORT).show()
                clearInputs(etBookId, etBookTitle, etBookAuthor)
                refreshUI(tvStats, tvDisplay)
            }
        }

        btnUpdateBook.setOnClickListener {
            val idStr = etBookId.text.toString()
            val judul = etBookTitle.text.toString()
            val pengarang = etBookAuthor.text.toString()
            if (idStr.isNotEmpty() && judul.isNotEmpty()) {
                dbHelper.updateBuku(idStr.toInt(), judul, pengarang, 2024, 5)
                Toast.makeText(this, "Buku diperbarui", Toast.LENGTH_SHORT).show()
                refreshUI(tvStats, tvDisplay)
            }
        }

        btnDeleteBook.setOnClickListener {
            val idStr = etBookId.text.toString()
            if (idStr.isNotEmpty()) {
                dbHelper.deleteBuku(idStr.toInt())
                Toast.makeText(this, "Buku dihapus", Toast.LENGTH_SHORT).show()
                refreshUI(tvStats, tvDisplay)
            }
        }

        // --- LOGIKA ANGGOTA ---
        btnAddMember.setOnClickListener {
            val nama = etMemberName.text.toString()
            if (nama.isNotEmpty()) {
                dbHelper.addAnggota(nama, "${nama.lowercase()}@mail.com", "08123")
                Toast.makeText(this, "Anggota terdaftar", Toast.LENGTH_SHORT).show()
                etMemberName.text.clear()
                refreshUI(tvStats, tvDisplay)
            }
        }

        btnUpdateMember.setOnClickListener {
            val idStr = etMemberId.text.toString()
            val nama = etMemberName.text.toString()
            if (idStr.isNotEmpty() && nama.isNotEmpty()) {
                dbHelper.updateAnggota(idStr.toInt(), nama, "${nama.lowercase()}@mail.com", "08123")
                Toast.makeText(this, "Profil diperbarui", Toast.LENGTH_SHORT).show()
                refreshUI(tvStats, tvDisplay)
            }
        }

        // --- LOGIKA TRANSAKSI ---
        btnBorrow.setOnClickListener {
            val bId = etBorrowBookId.text.toString()
            val aId = etBorrowMemberId.text.toString()
            if (bId.isNotEmpty() && aId.isNotEmpty()) {
                val result = dbHelper.addPeminjaman(bId.toInt(), aId.toInt())
                when (result) {
                    -2L -> Toast.makeText(this, "Stok buku habis!", Toast.LENGTH_SHORT).show()
                    -1L -> Toast.makeText(this, "Gagal pinjam", Toast.LENGTH_SHORT).show()
                    else -> Toast.makeText(this, "Peminjaman Berhasil", Toast.LENGTH_SHORT).show()
                }
                refreshUI(tvStats, tvDisplay)
            }
        }

        btnReturn.setOnClickListener {
            val idStr = etReturnBorrowId.text.toString()
            if (idStr.isNotEmpty()) {
                val rows = dbHelper.kembalikanBuku(idStr.toInt())
                if (rows > 0) Toast.makeText(this, "Buku kembali, stok bertambah", Toast.LENGTH_SHORT).show()
                else if (rows == -1) Toast.makeText(this, "Buku sudah kembali", Toast.LENGTH_SHORT).show()
                else Toast.makeText(this, "ID tidak ditemukan", Toast.LENGTH_SHORT).show()
                refreshUI(tvStats, tvDisplay)
            }
        }

        btnShowData.setOnClickListener { refreshUI(tvStats, tvDisplay) }

        // Initial Load
        refreshUI(tvStats, tvDisplay)
    }

    private fun clearInputs(vararg editTexts: EditText) {
        for (et in editTexts) et.text.clear()
    }

    @SuppressLint("SetTextI18n")
    private fun refreshUI(tvStats: TextView, tvDisplay: TextView) {
        // 1. Update Dashboard Stats (Menggunakan Query 2)
        val statsCursor = dbHelper.getQueryStats()
        if (statsCursor.moveToFirst()) {
            val totalBuku = statsCursor.getInt(0)
            val totalAnggota = statsCursor.getInt(1)
            val sedangPinjam = statsCursor.getInt(2)
            val totalStok = statsCursor.getInt(3)
            tvStats.text = "Dashboard: $totalBuku Buku | $totalAnggota Anggota | $sedangPinjam Dipinjam | Total Stok: $totalStok"
        }
        statsCursor.close()

        // 2. Update Laporan Peminjaman Aktif (Menggunakan Query 1)
        val sb = StringBuilder()
        sb.append("--- LAPORAN PEMINJAMAN AKTIF (JOIN) ---\n")
        val aktifCursor = dbHelper.getQueryAktif()
        if (aktifCursor.moveToFirst()) {
            do {
                val id = aktifCursor.getInt(0)
                val judul = aktifCursor.getString(1)
                val nama = aktifCursor.getString(3)
                val tgl = aktifCursor.getString(5)
                val hari = aktifCursor.getInt(6)
                sb.append("ID:$id | $nama meminjam '$judul'\nTgl: $tgl ($hari hari lalu)\n-------------------\n")
            } while (aktifCursor.moveToNext())
        } else {
            sb.append("(Tidak ada peminjaman aktif)\n")
        }
        aktifCursor.close()

        // 3. Menampilkan Buku Terpopuler (Menggunakan Query 3)
        sb.append("\n--- 5 BUKU TERPOPULER ---\n")
        val populerCursor = dbHelper.getQueryPopuler()
        if (populerCursor.moveToFirst()) {
            var rank = 1
            do {
                val judul = populerCursor.getString(0)
                val freq = populerCursor.getInt(2)
                sb.append("$rank. $judul ($freq kali dipinjam)\n")
                rank++
            } while (populerCursor.moveToNext())
        }
        populerCursor.close()

        tvDisplay.text = sb.toString()
    }
}
