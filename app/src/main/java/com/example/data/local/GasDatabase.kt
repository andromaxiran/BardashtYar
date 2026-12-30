package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.DailyReportDao
import com.example.data.local.dao.DiscrepancyDao
import com.example.data.local.dao.FittingDao
import com.example.data.local.dao.PipelineDao
import com.example.data.local.dao.ProjectDao
import com.example.data.local.dao.RiserDao
import com.example.data.local.dao.SketchDao
import com.example.data.local.dao.WeldDao
import com.example.data.local.dao.WelderDao
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.DailyReportEntity
import com.example.data.local.entity.DiscrepancyEntity
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.SketchDocumentEntity
import com.example.data.local.entity.WeldEntity
import com.example.data.local.entity.WelderEntity

@Database(
    entities = [
        ProjectEntity::class,
        PipelineEntity::class,
        WeldEntity::class,
        FittingEntity::class,
        RiserEntity::class,
        WelderEntity::class,
        DailyReportEntity::class,
        DiscrepancyEntity::class,
        SketchDocumentEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GasDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun pipelineDao(): PipelineDao
    abstract fun weldDao(): WeldDao
    abstract fun fittingDao(): FittingDao
    abstract fun riserDao(): RiserDao
    abstract fun welderDao(): WelderDao
    abstract fun dailyReportDao(): DailyReportDao
    abstract fun discrepancyDao(): DiscrepancyDao
    abstract fun sketchDao(): SketchDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: GasDatabase? = null

        fun getInstance(context: Context): GasDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GasDatabase::class.java,
                    "gas_bardasht_yar.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
