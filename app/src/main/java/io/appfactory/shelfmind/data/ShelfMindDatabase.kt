package io.appfactory.shelfmind.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pantry_items")
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String?,
    val zone: String,
    val quantity: Int,
    val addedDay: Long,
    val expiresDay: Long,
    val category: String,
    val consumedAt: Long?,
)

@Entity(tableName = "grocery")
data class GroceryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String?,
    val zone: String,
    val checked: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "barcode_memory")
data class BarcodeMemoryEntity(
    @PrimaryKey val barcode: String,
    val name: String,
    val zone: String,
    val shelfLifeDays: Int,
    val category: String,
)

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_items WHERE consumedAt IS NULL ORDER BY expiresDay ASC, addedDay ASC, id ASC")
    fun observeActive(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items WHERE consumedAt IS NOT NULL ORDER BY consumedAt DESC LIMIT 20")
    fun observeRecentlyConsumed(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items WHERE consumedAt IS NULL ORDER BY expiresDay ASC, addedDay ASC, id ASC")
    suspend fun activeSnapshot(): List<PantryItemEntity>

    @Query("SELECT * FROM pantry_items ORDER BY id ASC")
    suspend fun allSnapshot(): List<PantryItemEntity>

    @Query("SELECT * FROM pantry_items WHERE id = :id")
    suspend fun byId(id: Long): PantryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PantryItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PantryItemEntity>)

    @Update
    suspend fun update(item: PantryItemEntity)

    @Query("UPDATE pantry_items SET consumedAt = :consumedAt WHERE id = :id")
    suspend fun setConsumedAt(id: Long, consumedAt: Long?)

    @Query("DELETE FROM pantry_items WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface GroceryDao {
    @Query("SELECT * FROM grocery ORDER BY checked ASC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<GroceryEntity>>

    @Query("SELECT * FROM grocery ORDER BY id ASC")
    suspend fun snapshot(): List<GroceryEntity>

    @Query("SELECT COUNT(*) FROM grocery WHERE LOWER(name) = LOWER(:name) AND checked = 0")
    suspend fun openCountByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: GroceryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<GroceryEntity>)

    @Query("UPDATE grocery SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM grocery WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM grocery WHERE checked = 1")
    suspend fun clearChecked()
}

@Dao
interface BarcodeMemoryDao {
    @Query("SELECT * FROM barcode_memory WHERE barcode = :barcode")
    suspend fun find(barcode: String): BarcodeMemoryEntity?

    @Query("SELECT * FROM barcode_memory ORDER BY name ASC")
    fun observeAll(): Flow<List<BarcodeMemoryEntity>>

    @Query("SELECT * FROM barcode_memory ORDER BY name ASC")
    suspend fun snapshot(): List<BarcodeMemoryEntity>

    @Query("SELECT COUNT(*) FROM barcode_memory")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BarcodeMemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BarcodeMemoryEntity>)

    @Query("DELETE FROM barcode_memory WHERE barcode = :barcode")
    suspend fun delete(barcode: String)
}

@Database(
    entities = [PantryItemEntity::class, GroceryEntity::class, BarcodeMemoryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ShelfMindDatabase : RoomDatabase() {
    abstract fun pantryDao(): PantryDao

    abstract fun groceryDao(): GroceryDao

    abstract fun barcodeDao(): BarcodeMemoryDao
}

fun PantryItemEntity.toDomain(): PantryItem = PantryItem(
    id = id,
    name = name,
    barcode = barcode,
    zone = StorageZone.fromRaw(zone),
    quantity = quantity,
    addedDay = addedDay,
    expiresDay = expiresDay,
    category = category,
    consumedAt = consumedAt,
)

fun PantryItem.toEntity(): PantryItemEntity = PantryItemEntity(
    id = id,
    name = name,
    barcode = barcode,
    zone = zone.name,
    quantity = quantity,
    addedDay = addedDay,
    expiresDay = expiresDay,
    category = category,
    consumedAt = consumedAt,
)

fun GroceryEntity.toDomain(): GroceryEntry =
    GroceryEntry(id, name, barcode, StorageZone.fromRaw(zone), checked, createdAt)

fun GroceryEntry.toEntity(): GroceryEntity = GroceryEntity(id, name, barcode, zone.name, checked, createdAt)

fun BarcodeMemoryEntity.toDomain(): BarcodeMemory =
    BarcodeMemory(barcode, name, StorageZone.fromRaw(zone), shelfLifeDays, category)

fun BarcodeMemory.toEntity(): BarcodeMemoryEntity =
    BarcodeMemoryEntity(barcode, name, zone.name, shelfLifeDays, category)
