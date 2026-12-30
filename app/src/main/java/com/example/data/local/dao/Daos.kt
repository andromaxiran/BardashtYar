package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProjectById(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: ProjectEntity): Long

    @Update
    suspend fun update(project: ProjectEntity)

    @Delete
    suspend fun delete(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface PipelineDao {
    @Query("SELECT * FROM pipelines WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<PipelineEntity>>

    @Query("SELECT * FROM pipelines")
    fun observeAll(): Flow<List<PipelineEntity>>

    @Query("SELECT * FROM pipelines WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectOnce(projectId: Long): List<PipelineEntity>

    @Query("SELECT * FROM pipelines")
    suspend fun getAllOnce(): List<PipelineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PipelineEntity): Long

    @Update
    suspend fun update(item: PipelineEntity)

    @Delete
    suspend fun delete(item: PipelineEntity)
}

@Dao
interface WeldDao {
    @Query("SELECT * FROM welds WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<WeldEntity>>

    @Query("SELECT * FROM welds")
    fun observeAll(): Flow<List<WeldEntity>>

    @Query("SELECT * FROM welds WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectOnce(projectId: Long): List<WeldEntity>

    @Query("SELECT * FROM welds")
    suspend fun getAllOnce(): List<WeldEntity>

    @Query("SELECT COUNT(*) FROM welds WHERE projectId = :projectId AND LOWER(TRIM(weldNumber)) = LOWER(TRIM(:weldNumber)) AND id != :excludeId")
    suspend fun countDuplicateWeldNumber(projectId: Long, weldNumber: String, excludeId: Long = 0L): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: WeldEntity): Long

    @Update
    suspend fun update(item: WeldEntity)

    @Delete
    suspend fun delete(item: WeldEntity)
}

@Dao
interface FittingDao {
    @Query("SELECT * FROM fittings WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<FittingEntity>>

    @Query("SELECT * FROM fittings")
    fun observeAll(): Flow<List<FittingEntity>>

    @Query("SELECT * FROM fittings WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectOnce(projectId: Long): List<FittingEntity>

    @Query("SELECT * FROM fittings")
    suspend fun getAllOnce(): List<FittingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FittingEntity): Long

    @Update
    suspend fun update(item: FittingEntity)

    @Delete
    suspend fun delete(item: FittingEntity)
}

@Dao
interface RiserDao {
    @Query("SELECT * FROM risers WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<RiserEntity>>

    @Query("SELECT * FROM risers")
    fun observeAll(): Flow<List<RiserEntity>>

    @Query("SELECT * FROM risers WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectOnce(projectId: Long): List<RiserEntity>

    @Query("SELECT * FROM risers")
    suspend fun getAllOnce(): List<RiserEntity>

    @Query("SELECT COUNT(*) FROM risers WHERE projectId = :projectId AND LOWER(TRIM(riserNumber)) = LOWER(TRIM(:riserNumber)) AND id != :excludeId")
    suspend fun countDuplicateRiserNumber(projectId: Long, riserNumber: String, excludeId: Long = 0L): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: RiserEntity): Long

    @Update
    suspend fun update(item: RiserEntity)

    @Delete
    suspend fun delete(item: RiserEntity)
}

@Dao
interface WelderDao {
    @Query("SELECT * FROM welders WHERE projectId = :projectId ORDER BY fullName ASC")
    fun observeByProject(projectId: Long): Flow<List<WelderEntity>>

    @Query("SELECT * FROM welders")
    fun observeAll(): Flow<List<WelderEntity>>

    @Query("SELECT * FROM welders WHERE projectId = :projectId ORDER BY fullName ASC")
    suspend fun getByProjectOnce(projectId: Long): List<WelderEntity>

    @Query("SELECT * FROM welders")
    suspend fun getAllOnce(): List<WelderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WelderEntity): Long

    @Update
    suspend fun update(item: WelderEntity)

    @Delete
    suspend fun delete(item: WelderEntity)
}

@Dao
interface DailyReportDao {
    @Query("SELECT * FROM daily_reports WHERE projectId = :projectId ORDER BY dateShamsi DESC, createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<DailyReportEntity>>

    @Query("SELECT * FROM daily_reports WHERE projectId = :projectId ORDER BY dateShamsi ASC")
    suspend fun getByProjectOnce(projectId: Long): List<DailyReportEntity>

    @Query("SELECT * FROM daily_reports")
    suspend fun getAllOnce(): List<DailyReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DailyReportEntity): Long

    @Update
    suspend fun update(item: DailyReportEntity)

    @Delete
    suspend fun delete(item: DailyReportEntity)
}

@Dao
interface DiscrepancyDao {
    @Query("SELECT * FROM discrepancies WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: Long): Flow<List<DiscrepancyEntity>>

    @Query("SELECT * FROM discrepancies")
    fun observeAll(): Flow<List<DiscrepancyEntity>>

    @Query("SELECT * FROM discrepancies WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectOnce(projectId: Long): List<DiscrepancyEntity>

    @Query("SELECT * FROM discrepancies")
    suspend fun getAllOnce(): List<DiscrepancyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DiscrepancyEntity): Long

    @Update
    suspend fun update(item: DiscrepancyEntity)

    @Delete
    suspend fun delete(item: DiscrepancyEntity)
}

@Dao
interface SketchDao {
    @Query("SELECT * FROM sketches WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeByProject(projectId: Long): Flow<List<SketchDocumentEntity>>

    @Query("SELECT * FROM sketches WHERE projectId = :projectId ORDER BY updatedAt DESC")
    suspend fun getByProjectOnce(projectId: Long): List<SketchDocumentEntity>

    @Query("SELECT * FROM sketches WHERE id = :id")
    suspend fun getById(id: Long): SketchDocumentEntity?

    @Query("SELECT * FROM sketches")
    suspend fun getAllOnce(): List<SketchDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SketchDocumentEntity): Long

    @Update
    suspend fun update(item: SketchDocumentEntity)

    @Delete
    suspend fun delete(item: SketchDocumentEntity)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE projectId = :projectId ORDER BY timestampMillis DESC LIMIT 200")
    fun observeByProject(projectId: Long): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AuditLogEntity): Long
}
