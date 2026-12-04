package li.gkd.db

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * 每个应用的跳过策略。只存非默认值：没有记录 = 跟随全局默认模式。
 *
 * mode 取值见 `li.gkd.app.identify.AppStrategyMode`，这里只存 Int，避免 gkd-db 依赖 UI 层。
 */
@Serializable
@Entity(tableName = "app_strategy")
data class AppStrategy(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "mode") val mode: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
) {
    @Dao
    interface AppStrategyDao {
        @Query("SELECT * FROM app_strategy") fun observeAll(): Flow<List<AppStrategy>>

        @Query("SELECT * FROM app_strategy") suspend fun queryAll(): List<AppStrategy>

        @Query("SELECT COUNT(*) FROM app_strategy WHERE mode = :mode") fun countByMode(mode: Int): Flow<Int>

        @Upsert suspend fun upsert(value: AppStrategy)

        @Query("DELETE FROM app_strategy WHERE package_name = :packageName")
        suspend fun delete(packageName: String)

        @Query("DELETE FROM app_strategy") suspend fun clear()
    }
}
