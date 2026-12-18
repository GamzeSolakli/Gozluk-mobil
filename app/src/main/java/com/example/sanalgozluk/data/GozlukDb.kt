package com.example.sanalgozluk.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "kayitli_denemeler")
data class KayitliDeneme(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val yuzTipi: String,
    val gozlukAdi: String,
    val gorselYolu: String,
    val tarih: String
)

@Dao
interface DenemeDao {
    @Query("SELECT * FROM kayitli_denemeler ORDER BY id DESC")
    fun tumDenemeleriGetir(): Flow<List<KayitliDeneme>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun denemeEkle(deneme: KayitliDeneme)

    @Delete
    suspend fun denemeSil(deneme: KayitliDeneme)
}

@Database(entities = [KayitliDeneme::class], version = 1, exportSchema = false)
abstract class GozlukDb : RoomDatabase() {
    abstract fun denemeDao(): DenemeDao

    companion object {
        @Volatile
        private var ORNEK: GozlukDb? = null

        fun veritabaniGetir(context: Context): GozlukDb = ORNEK ?: synchronized(this) {
            ORNEK ?: Room.databaseBuilder(
                context.applicationContext,
                GozlukDb::class.java,
                "sanal_gozluk_veritabani"
            ).build().also { ORNEK = it }
        }
    }
}
