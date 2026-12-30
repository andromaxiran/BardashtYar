package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val contractNumber: String,
    val agreementNumber: String,
    val contractorCompany: String,
    val employer: String,
    val gasRegion: String,
    val supervisorName: String,
    val siteManagerName: String,
    val surveyorName: String,
    val startDateShamsi: String,
    val endDateShamsi: String,
    val geographicArea: String,
    val projectType: String, // شبکه‌گذاری، انشعاب، اصلاح شبکه، جابه‌جایی شبکه
    val description: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pipelines",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class PipelineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val lineId: String,
    val segmentNumber: String,
    val pipeType: String, // پلی‌اتیلن / فولادی
    val diameter: String,
    val thickness: String,
    val networkPressure: String,
    val material: String,
    val standard: String,
    val batchNumber: String,
    val executedLength: Double,
    val cumulativeMeterage: Double,
    val burialDepth: Double,
    val trenchWidth: Double,
    val executionDateShamsi: String,
    val streetName: String,
    val alleyName: String,
    val routeFromA: String,
    val routeToB: String,
    val startLat: Double? = null,
    val startLon: Double? = null,
    val startUtmEasting: Double? = null,
    val startUtmNorthing: Double? = null,
    val startUtmZone: String = "",
    val endLat: Double? = null,
    val endLon: Double? = null,
    val endUtmEasting: Double? = null,
    val endUtmNorthing: Double? = null,
    val endUtmZone: String = "",
    val contractorName: String,
    val executionStatus: String,
    val photoUri: String = "",
    val description: String = "",
    val hasSketch: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "welds",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"),
        Index(value = ["projectId", "weldNumber"], unique = true)
    ]
)
data class WeldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val weldNumber: String,
    val segmentOneNumber: String,
    val segmentTwoNumber: String,
    val weldType: String,
    val jointType: String,
    val diameter: String,
    val welderId: Long? = null,
    val welderName: String,
    val welderCode: String,
    val weldDateShamsi: String,
    val weldTime: String,
    val weldingMachine: String,
    val machineNumber: String,
    val weldingMethod: String,
    val status: String, // انجام‌شده، در انتظار بازرسی، تأییدشده، مردود، نیازمند اصلاح
    val testResult: String,
    val qcReportNumber: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val utmEasting: Double? = null,
    val utmNorthing: Double? = null,
    val utmZone: String = "",
    val photoUri: String = "",
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fittings",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class FittingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val fittingNumber: String,
    val fittingType: String, // سه‌راهی، زانویی، تبدیل، بوشن، کپ، شیر، فلنج، الکتروفیوژن، بات‌فیوژن، انشعاب‌گیر، سایر
    val diameter: String,
    val material: String,
    val installLocation: String,
    val relatedWeldNumbers: String,
    val lineNumber: String,
    val installMeterage: Double,
    val lat: Double? = null,
    val lon: Double? = null,
    val utmEasting: Double? = null,
    val utmNorthing: Double? = null,
    val utmZone: String = "",
    val photoUri: String = "",
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "risers",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"),
        Index(value = ["projectId", "riserNumber"], unique = true)
    ]
)
data class RiserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val riserNumber: String,
    val subscriptionNumber: String,
    val fileNumber: String,
    val ownerFirstName: String,
    val ownerLastName: String,
    val fullAddress: String,
    val streetName: String,
    val alleyName: String,
    val buildingPlaque: String,
    val phoneNumber: String,
    val propertyType: String,
    val riserDiameter: String,
    val pipeMaterial: String,
    val executedLength: Double,
    val mainLineConnectionPoint: String,
    val connectionWeldNumber: String,
    val connectionType: String,
    val distanceFromCurbOrWall: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val utmEasting: Double? = null,
    val utmNorthing: Double? = null,
    val utmZone: String = "",
    val executionDateShamsi: String,
    val contractorName: String,
    val executorName: String,
    val status: String,
    val photoUri: String = "",
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "welders",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class WelderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val fullName: String,
    val welderCode: String,
    val certificateNumber: String,
    val specialty: String,
    val allowedMethods: String,
    val allowedDiameters: String,
    val certExpiryShamsi: String,
    val contractorCompany: String,
    val phoneNumber: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_reports",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class DailyReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val dateShamsi: String,
    val executionArea: String,
    val dailyPipeMeterage: Double,
    val weldCount: Int,
    val fittingCount: Int,
    val riserCount: Int,
    val liveGasRiserCount: Int,
    val excavationCount: Int,
    val progressPercent: Double,
    val surveyorName: String,
    val supervisorName: String,
    val workStatus: String,
    val executionIssues: String,
    val description: String,
    val photoUrisJoined: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "discrepancies",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class DiscrepancyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val category: String,
    val referenceCode: String,
    val approvedSpec: String,
    val actualExecutedSpec: String,
    val streetOrLocation: String,
    val severity: String,
    val status: String,
    val description: String,
    val dateShamsi: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sketches",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class SketchDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val scaleText: String,
    val streetName: String,
    val alleyName: String,
    val northAngleDeg: Float = 0f,
    val technicalNotes: String = "",
    val elementsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("projectId")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val actionType: String, // ایجاد، ویرایش، حذف، پشتیبان‌گیری، گزارش
    val entityType: String,
    val entitySummary: String,
    val actorName: String,
    val actorRole: String,
    val timestampShamsi: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
