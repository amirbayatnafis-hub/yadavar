package ir.yadavar.app.data

import androidx.room.*

@Entity(tableName = "plans")
data class Plan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** روز به‌صورت JDN (شماره روز ژولینی) — مستقل از تقویم */
    val jdn: Int,
    val title: String,
    val note: String = "",
    /** ساعت به‌صورت دقیقه از نیمه‌شب (مثلاً 8*60+30) */
    val timeMinutes: Int,
    /** آیا یادآوری فعال است */
    val reminderEnabled: Boolean = true,
    /** تکرار: 0=یک‌بار، 1=روزانه، 2=هفتگی، 3=ماهانه(شمسی) */
    val repeat: Int = 0,
    /** نوع: جلسه، پیگیری مشتری، قرار ملاقات، یادآوری ساده */
    val kind: String = "جلسه",
    /** لینک جلسه (اسکای‌روم، گوگل‌میت و...) — اختیاری */
    val link: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val leadMinutes: Int = 0
)

@Dao
interface PlanDao {
    @Query("SELECT * FROM plans WHERE jdn = :jdn ORDER BY timeMinutes")
    suspend fun plansForDay(jdn: Int): List<Plan>

    @Query("SELECT * FROM plans ORDER BY jdn, timeMinutes")
    suspend fun all(): List<Plan>

    @Query("SELECT * FROM plans WHERE jdn >= :today ORDER BY jdn, timeMinutes LIMIT 1")
    suspend fun nextPlan(today: Int): Plan?

    @Query("SELECT * FROM plans WHERE id = :id")
    suspend fun byId(id: Long): Plan?

    @Query("SELECT * FROM plans WHERE reminderEnabled = 1")
    suspend fun withReminder(): List<Plan>

    @Query("SELECT * FROM plans WHERE jdn >= :today ORDER BY jdn, timeMinutes")
    suspend fun plansFromDay(today: Int): List<Plan>

    @Insert
    suspend fun insert(plan: Plan): Long

    @Update
    suspend fun update(plan: Plan)

    @Delete
    suspend fun delete(plan: Plan)

    @Query("DELETE FROM plans WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [Plan::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun planDao(): PlanDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** مایگریشن نسخه 1 به 2: افزودن ستون link */
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plans ADD COLUMN link TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: android.content.Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: androidx.room.Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "yadavar.db"
                )
                    .addMigrations(MIGRATION_1_2, object : androidx.room.migration.Migration(2, 3) {
                        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            db.execSQL("ALTER TABLE plans ADD COLUMN leadMinutes INTEGER NOT NULL DEFAULT 0")
                        }
                    })
                    .build().also { instance = it }
            }
    }
}
