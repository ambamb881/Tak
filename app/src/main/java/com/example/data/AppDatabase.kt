package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.VoucherCard
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "router_configs")
data class RouterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val passwordEncrypted: String,
    val useSsl: Boolean,
    val version: String = "v5.21",
    val connectionType: String = "API",
    val isDefault: Boolean = false
)

@Entity(tableName = "voucher_batches")
data class VoucherBatchEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val profile: String,
    val count: Int,
    val price: Double,
    val timeLimit: String,
    val dataLimitBytes: Long,
    val cardsJson: String // serialized list of VoucherCard
)

@Entity(tableName = "user_templates")
data class UserTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val profile: String,
    val timeLimit: String,
    val dataLimitBytes: Long,
    val price: Double
)

class Converters {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val type = Types.newParameterizedType(List::class.java, VoucherCard::class.java)
    private val adapter = moshi.adapter<List<VoucherCard>>(type)

    @TypeConverter
    fun fromCardsList(cards: List<VoucherCard>?): String {
        return adapter.toJson(cards ?: emptyList())
    }

    @TypeConverter
    fun toCardsList(json: String?): List<VoucherCard> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

@Dao
interface RouterDao {
    @Query("SELECT * FROM router_configs")
    fun getAllRouters(): Flow<List<RouterEntity>>

    @Query("SELECT * FROM router_configs WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultRouter(): RouterEntity?

    @Query("UPDATE router_configs SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRouter(router: RouterEntity)

    @Query("DELETE FROM router_configs WHERE id = :id")
    suspend fun deleteRouter(id: String)
}

@Dao
interface VoucherDao {
    @Query("SELECT * FROM voucher_batches ORDER BY createdAt DESC")
    fun getAllBatches(): Flow<List<VoucherBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: VoucherBatchEntity)

    @Query("DELETE FROM voucher_batches WHERE id = :id")
    suspend fun deleteBatch(id: String)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM user_templates")
    fun getAllTemplates(): Flow<List<UserTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: UserTemplateEntity)

    @Query("DELETE FROM user_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)
}

@Database(
    entities = [RouterEntity::class, VoucherBatchEntity::class, UserTemplateEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routerDao(): RouterDao
    abstract fun voucherDao(): VoucherDao
    abstract fun templateDao(): TemplateDao
}
