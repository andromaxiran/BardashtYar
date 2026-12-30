package com.example.data

import androidx.room.withTransaction
import com.example.data.local.GasDatabase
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
import com.example.util.SecurityCryptoUtils
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupRestoreSummary(
    val projectsCount: Int,
    val pipelinesCount: Int,
    val weldsCount: Int,
    val risersCount: Int,
    val sketchesCount: Int
)

class BackupRestoreManager(private val db: GasDatabase) {

    suspend fun exportFullBackup(password: String?): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "GasBardashtYar")
        root.put("version", 1)
        root.put("exportedAtShamsi", ShamsiDateUtils.nowTimestampShamsi())
        root.put("exportedAtMillis", System.currentTimeMillis())

        val projectsArr = JSONArray()
        db.projectDao().getAllProjectsOnce().forEach { p ->
            projectsArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("contractNumber", p.contractNumber)
                put("agreementNumber", p.agreementNumber)
                put("contractorCompany", p.contractorCompany)
                put("employer", p.employer)
                put("gasRegion", p.gasRegion)
                put("supervisorName", p.supervisorName)
                put("siteManagerName", p.siteManagerName)
                put("surveyorName", p.surveyorName)
                put("startDateShamsi", p.startDateShamsi)
                put("endDateShamsi", p.endDateShamsi)
                put("geographicArea", p.geographicArea)
                put("projectType", p.projectType)
                put("description", p.description)
                put("isActive", p.isActive)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
            })
        }
        root.put("projects", projectsArr)

        val pipelinesArr = JSONArray()
        db.pipelineDao().getAllOnce().forEach { l ->
            pipelinesArr.put(JSONObject().apply {
                put("id", l.id)
                put("projectId", l.projectId)
                put("lineId", l.lineId)
                put("segmentNumber", l.segmentNumber)
                put("pipeType", l.pipeType)
                put("diameter", l.diameter)
                put("thickness", l.thickness)
                put("networkPressure", l.networkPressure)
                put("material", l.material)
                put("standard", l.standard)
                put("batchNumber", l.batchNumber)
                put("executedLength", l.executedLength)
                put("cumulativeMeterage", l.cumulativeMeterage)
                put("burialDepth", l.burialDepth)
                put("trenchWidth", l.trenchWidth)
                put("executionDateShamsi", l.executionDateShamsi)
                put("streetName", l.streetName)
                put("alleyName", l.alleyName)
                put("routeFromA", l.routeFromA)
                put("routeToB", l.routeToB)
                putNullableDouble(this, "startLat", l.startLat)
                putNullableDouble(this, "startLon", l.startLon)
                putNullableDouble(this, "startUtmEasting", l.startUtmEasting)
                putNullableDouble(this, "startUtmNorthing", l.startUtmNorthing)
                put("startUtmZone", l.startUtmZone)
                putNullableDouble(this, "endLat", l.endLat)
                putNullableDouble(this, "endLon", l.endLon)
                putNullableDouble(this, "endUtmEasting", l.endUtmEasting)
                putNullableDouble(this, "endUtmNorthing", l.endUtmNorthing)
                put("endUtmZone", l.endUtmZone)
                put("contractorName", l.contractorName)
                put("executionStatus", l.executionStatus)
                put("photoUri", l.photoUri)
                put("description", l.description)
                put("hasSketch", l.hasSketch)
                put("createdAt", l.createdAt)
            })
        }
        root.put("pipelines", pipelinesArr)

        val weldsArr = JSONArray()
        db.weldDao().getAllOnce().forEach { w ->
            weldsArr.put(JSONObject().apply {
                put("id", w.id)
                put("projectId", w.projectId)
                put("weldNumber", w.weldNumber)
                put("segmentOneNumber", w.segmentOneNumber)
                put("segmentTwoNumber", w.segmentTwoNumber)
                put("weldType", w.weldType)
                put("jointType", w.jointType)
                put("diameter", w.diameter)
                if (w.welderId != null) put("welderId", w.welderId)
                put("welderName", w.welderName)
                put("welderCode", w.welderCode)
                put("weldDateShamsi", w.weldDateShamsi)
                put("weldTime", w.weldTime)
                put("weldingMachine", w.weldingMachine)
                put("machineNumber", w.machineNumber)
                put("weldingMethod", w.weldingMethod)
                put("status", w.status)
                put("testResult", w.testResult)
                put("qcReportNumber", w.qcReportNumber)
                putNullableDouble(this, "lat", w.lat)
                putNullableDouble(this, "lon", w.lon)
                putNullableDouble(this, "utmEasting", w.utmEasting)
                putNullableDouble(this, "utmNorthing", w.utmNorthing)
                put("utmZone", w.utmZone)
                put("photoUri", w.photoUri)
                put("description", w.description)
                put("createdAt", w.createdAt)
            })
        }
        root.put("welds", weldsArr)

        val fittingsArr = JSONArray()
        db.fittingDao().getAllOnce().forEach { f ->
            fittingsArr.put(JSONObject().apply {
                put("id", f.id)
                put("projectId", f.projectId)
                put("fittingNumber", f.fittingNumber)
                put("fittingType", f.fittingType)
                put("diameter", f.diameter)
                put("material", f.material)
                put("installLocation", f.installLocation)
                put("relatedWeldNumbers", f.relatedWeldNumbers)
                put("lineNumber", f.lineNumber)
                put("installMeterage", f.installMeterage)
                putNullableDouble(this, "lat", f.lat)
                putNullableDouble(this, "lon", f.lon)
                putNullableDouble(this, "utmEasting", f.utmEasting)
                putNullableDouble(this, "utmNorthing", f.utmNorthing)
                put("utmZone", f.utmZone)
                put("photoUri", f.photoUri)
                put("description", f.description)
                put("createdAt", f.createdAt)
            })
        }
        root.put("fittings", fittingsArr)

        val risersArr = JSONArray()
        db.riserDao().getAllOnce().forEach { r ->
            risersArr.put(JSONObject().apply {
                put("id", r.id)
                put("projectId", r.projectId)
                put("riserNumber", r.riserNumber)
                put("subscriptionNumber", r.subscriptionNumber)
                put("fileNumber", r.fileNumber)
                put("ownerFirstName", r.ownerFirstName)
                put("ownerLastName", r.ownerLastName)
                put("fullAddress", r.fullAddress)
                put("streetName", r.streetName)
                put("alleyName", r.alleyName)
                put("buildingPlaque", r.buildingPlaque)
                put("phoneNumber", r.phoneNumber)
                put("propertyType", r.propertyType)
                put("riserDiameter", r.riserDiameter)
                put("pipeMaterial", r.pipeMaterial)
                put("executedLength", r.executedLength)
                put("mainLineConnectionPoint", r.mainLineConnectionPoint)
                put("connectionWeldNumber", r.connectionWeldNumber)
                put("connectionType", r.connectionType)
                put("distanceFromCurbOrWall", r.distanceFromCurbOrWall)
                putNullableDouble(this, "lat", r.lat)
                putNullableDouble(this, "lon", r.lon)
                putNullableDouble(this, "utmEasting", r.utmEasting)
                putNullableDouble(this, "utmNorthing", r.utmNorthing)
                put("utmZone", r.utmZone)
                put("executionDateShamsi", r.executionDateShamsi)
                put("contractorName", r.contractorName)
                put("executorName", r.executorName)
                put("status", r.status)
                put("photoUri", r.photoUri)
                put("description", r.description)
                put("createdAt", r.createdAt)
            })
        }
        root.put("risers", risersArr)

        val weldersArr = JSONArray()
        db.welderDao().getAllOnce().forEach { wr ->
            weldersArr.put(JSONObject().apply {
                put("id", wr.id)
                put("projectId", wr.projectId)
                put("fullName", wr.fullName)
                put("welderCode", wr.welderCode)
                put("certificateNumber", wr.certificateNumber)
                put("specialty", wr.specialty)
                put("allowedMethods", wr.allowedMethods)
                put("allowedDiameters", wr.allowedDiameters)
                put("certExpiryShamsi", wr.certExpiryShamsi)
                put("contractorCompany", wr.contractorCompany)
                put("phoneNumber", wr.phoneNumber)
                put("createdAt", wr.createdAt)
            })
        }
        root.put("welders", weldersArr)

        val dailyArr = JSONArray()
        db.dailyReportDao().getAllOnce().forEach { d ->
            dailyArr.put(JSONObject().apply {
                put("id", d.id)
                put("projectId", d.projectId)
                put("dateShamsi", d.dateShamsi)
                put("executionArea", d.executionArea)
                put("dailyPipeMeterage", d.dailyPipeMeterage)
                put("weldCount", d.weldCount)
                put("fittingCount", d.fittingCount)
                put("riserCount", d.riserCount)
                put("liveGasRiserCount", d.liveGasRiserCount)
                put("excavationCount", d.excavationCount)
                put("progressPercent", d.progressPercent)
                put("surveyorName", d.surveyorName)
                put("supervisorName", d.supervisorName)
                put("workStatus", d.workStatus)
                put("executionIssues", d.executionIssues)
                put("description", d.description)
                put("photoUrisJoined", d.photoUrisJoined)
                put("createdAt", d.createdAt)
            })
        }
        root.put("dailyReports", dailyArr)

        val discArr = JSONArray()
        db.discrepancyDao().getAllOnce().forEach { disc ->
            discArr.put(JSONObject().apply {
                put("id", disc.id)
                put("projectId", disc.projectId)
                put("title", disc.title)
                put("category", disc.category)
                put("referenceCode", disc.referenceCode)
                put("approvedSpec", disc.approvedSpec)
                put("actualExecutedSpec", disc.actualExecutedSpec)
                put("streetOrLocation", disc.streetOrLocation)
                put("severity", disc.severity)
                put("status", disc.status)
                put("description", disc.description)
                put("dateShamsi", disc.dateShamsi)
                put("createdAt", disc.createdAt)
            })
        }
        root.put("discrepancies", discArr)

        val sketchesArr = JSONArray()
        db.sketchDao().getAllOnce().forEach { s ->
            sketchesArr.put(JSONObject().apply {
                put("id", s.id)
                put("projectId", s.projectId)
                put("title", s.title)
                put("scaleText", s.scaleText)
                put("streetName", s.streetName)
                put("alleyName", s.alleyName)
                put("northAngleDeg", s.northAngleDeg.toDouble())
                put("technicalNotes", s.technicalNotes)
                put("elementsJson", s.elementsJson)
                put("createdAt", s.createdAt)
                put("updatedAt", s.updatedAt)
            })
        }
        root.put("sketches", sketchesArr)

        val jsonString = root.toString(2)
        if (!password.isNullOrBlank()) {
            SecurityCryptoUtils.encryptWithPassword(jsonString, password)
        } else {
            jsonString
        }
    }

    suspend fun restoreFullBackup(
        rawContent: String,
        password: String?,
        actorName: String,
        actorRole: String
    ): BackupRestoreSummary = withContext(Dispatchers.IO) {
        val jsonText = if (rawContent.trimStart().startsWith("GBY_ENC_V1:")) {
            require(!password.isNullOrBlank()) { "این فایل پشتیبان رمزگذاری شده است. لطفاً رمز عبور را وارد کنید." }
            SecurityCryptoUtils.decryptWithPassword(rawContent.trim(), password)
        } else {
            rawContent
        }

        val root = JSONObject(jsonText)
        require(root.optString("app") == "GasBardashtYar") { "فایل انتخاب‌شده متعلق به سامانه برداشت‌یار نیست." }

        val projects = root.optJSONArray("projects") ?: JSONArray()
        val pipelines = root.optJSONArray("pipelines") ?: JSONArray()
        val welds = root.optJSONArray("welds") ?: JSONArray()
        val fittings = root.optJSONArray("fittings") ?: JSONArray()
        val risers = root.optJSONArray("risers") ?: JSONArray()
        val welders = root.optJSONArray("welders") ?: JSONArray()
        val dailyReports = root.optJSONArray("dailyReports") ?: JSONArray()
        val discrepancies = root.optJSONArray("discrepancies") ?: JSONArray()
        val sketches = root.optJSONArray("sketches") ?: JSONArray()

        db.withTransaction {
            val projectIdMap = mutableMapOf<Long, Long>()

            for (i in 0 until projects.length()) {
                val obj = projects.getJSONObject(i)
                val oldId = obj.getLong("id")
                val newId = db.projectDao().insert(
                    ProjectEntity(
                        id = 0L,
                        name = obj.getString("name"),
                        contractNumber = obj.optString("contractNumber"),
                        agreementNumber = obj.optString("agreementNumber"),
                        contractorCompany = obj.optString("contractorCompany"),
                        employer = obj.optString("employer"),
                        gasRegion = obj.optString("gasRegion"),
                        supervisorName = obj.optString("supervisorName"),
                        siteManagerName = obj.optString("siteManagerName"),
                        surveyorName = obj.optString("surveyorName"),
                        startDateShamsi = obj.optString("startDateShamsi"),
                        endDateShamsi = obj.optString("endDateShamsi"),
                        geographicArea = obj.optString("geographicArea"),
                        projectType = obj.optString("projectType"),
                        description = obj.optString("description"),
                        isActive = obj.optBoolean("isActive", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                projectIdMap[oldId] = newId
            }

            for (i in 0 until welders.length()) {
                val o = welders.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.welderDao().insert(
                    WelderEntity(
                        projectId = mappedProject,
                        fullName = o.optString("fullName"),
                        welderCode = o.optString("welderCode"),
                        certificateNumber = o.optString("certificateNumber"),
                        specialty = o.optString("specialty"),
                        allowedMethods = o.optString("allowedMethods"),
                        allowedDiameters = o.optString("allowedDiameters"),
                        certExpiryShamsi = o.optString("certExpiryShamsi"),
                        contractorCompany = o.optString("contractorCompany"),
                        phoneNumber = o.optString("phoneNumber"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until pipelines.length()) {
                val o = pipelines.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.pipelineDao().insert(
                    PipelineEntity(
                        projectId = mappedProject,
                        lineId = o.optString("lineId"),
                        segmentNumber = o.optString("segmentNumber"),
                        pipeType = o.optString("pipeType"),
                        diameter = o.optString("diameter"),
                        thickness = o.optString("thickness"),
                        networkPressure = o.optString("networkPressure"),
                        material = o.optString("material"),
                        standard = o.optString("standard"),
                        batchNumber = o.optString("batchNumber"),
                        executedLength = o.optDouble("executedLength", 0.0),
                        cumulativeMeterage = o.optDouble("cumulativeMeterage", 0.0),
                        burialDepth = o.optDouble("burialDepth", 0.0),
                        trenchWidth = o.optDouble("trenchWidth", 0.0),
                        executionDateShamsi = o.optString("executionDateShamsi"),
                        streetName = o.optString("streetName"),
                        alleyName = o.optString("alleyName"),
                        routeFromA = o.optString("routeFromA"),
                        routeToB = o.optString("routeToB"),
                        startLat = optNullableDouble(o, "startLat"),
                        startLon = optNullableDouble(o, "startLon"),
                        startUtmEasting = optNullableDouble(o, "startUtmEasting"),
                        startUtmNorthing = optNullableDouble(o, "startUtmNorthing"),
                        startUtmZone = o.optString("startUtmZone"),
                        endLat = optNullableDouble(o, "endLat"),
                        endLon = optNullableDouble(o, "endLon"),
                        endUtmEasting = optNullableDouble(o, "endUtmEasting"),
                        endUtmNorthing = optNullableDouble(o, "endUtmNorthing"),
                        endUtmZone = o.optString("endUtmZone"),
                        contractorName = o.optString("contractorName"),
                        executionStatus = o.optString("executionStatus"),
                        photoUri = o.optString("photoUri"),
                        description = o.optString("description"),
                        hasSketch = o.optBoolean("hasSketch", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until welds.length()) {
                val o = welds.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                val wNum = o.optString("weldNumber")
                if (db.weldDao().countDuplicateWeldNumber(mappedProject, wNum) == 0) {
                    db.weldDao().insert(
                        WeldEntity(
                            projectId = mappedProject,
                            weldNumber = wNum,
                            segmentOneNumber = o.optString("segmentOneNumber"),
                            segmentTwoNumber = o.optString("segmentTwoNumber"),
                            weldType = o.optString("weldType"),
                            jointType = o.optString("jointType"),
                            diameter = o.optString("diameter"),
                            welderId = if (o.has("welderId")) o.optLong("welderId") else null,
                            welderName = o.optString("welderName"),
                            welderCode = o.optString("welderCode"),
                            weldDateShamsi = o.optString("weldDateShamsi"),
                            weldTime = o.optString("weldTime"),
                            weldingMachine = o.optString("weldingMachine"),
                            machineNumber = o.optString("machineNumber"),
                            weldingMethod = o.optString("weldingMethod"),
                            status = o.optString("status"),
                            testResult = o.optString("testResult"),
                            qcReportNumber = o.optString("qcReportNumber"),
                            lat = optNullableDouble(o, "lat"),
                            lon = optNullableDouble(o, "lon"),
                            utmEasting = optNullableDouble(o, "utmEasting"),
                            utmNorthing = optNullableDouble(o, "utmNorthing"),
                            utmZone = o.optString("utmZone"),
                            photoUri = o.optString("photoUri"),
                            description = o.optString("description"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            for (i in 0 until fittings.length()) {
                val o = fittings.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.fittingDao().insert(
                    FittingEntity(
                        projectId = mappedProject,
                        fittingNumber = o.optString("fittingNumber"),
                        fittingType = o.optString("fittingType"),
                        diameter = o.optString("diameter"),
                        material = o.optString("material"),
                        installLocation = o.optString("installLocation"),
                        relatedWeldNumbers = o.optString("relatedWeldNumbers"),
                        lineNumber = o.optString("lineNumber"),
                        installMeterage = o.optDouble("installMeterage", 0.0),
                        lat = optNullableDouble(o, "lat"),
                        lon = optNullableDouble(o, "lon"),
                        utmEasting = optNullableDouble(o, "utmEasting"),
                        utmNorthing = optNullableDouble(o, "utmNorthing"),
                        utmZone = o.optString("utmZone"),
                        photoUri = o.optString("photoUri"),
                        description = o.optString("description"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until risers.length()) {
                val o = risers.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                val rNum = o.optString("riserNumber")
                if (db.riserDao().countDuplicateRiserNumber(mappedProject, rNum) == 0) {
                    db.riserDao().insert(
                        RiserEntity(
                            projectId = mappedProject,
                            riserNumber = rNum,
                            subscriptionNumber = o.optString("subscriptionNumber"),
                            fileNumber = o.optString("fileNumber"),
                            ownerFirstName = o.optString("ownerFirstName"),
                            ownerLastName = o.optString("ownerLastName"),
                            fullAddress = o.optString("fullAddress"),
                            streetName = o.optString("streetName"),
                            alleyName = o.optString("alleyName"),
                            buildingPlaque = o.optString("buildingPlaque"),
                            phoneNumber = o.optString("phoneNumber"),
                            propertyType = o.optString("propertyType"),
                            riserDiameter = o.optString("riserDiameter"),
                            pipeMaterial = o.optString("pipeMaterial"),
                            executedLength = o.optDouble("executedLength", 0.0),
                            mainLineConnectionPoint = o.optString("mainLineConnectionPoint"),
                            connectionWeldNumber = o.optString("connectionWeldNumber"),
                            connectionType = o.optString("connectionType"),
                            distanceFromCurbOrWall = o.optString("distanceFromCurbOrWall"),
                            lat = optNullableDouble(o, "lat"),
                            lon = optNullableDouble(o, "lon"),
                            utmEasting = optNullableDouble(o, "utmEasting"),
                            utmNorthing = optNullableDouble(o, "utmNorthing"),
                            utmZone = o.optString("utmZone"),
                            executionDateShamsi = o.optString("executionDateShamsi"),
                            contractorName = o.optString("contractorName"),
                            executorName = o.optString("executorName"),
                            status = o.optString("status"),
                            photoUri = o.optString("photoUri"),
                            description = o.optString("description"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            for (i in 0 until dailyReports.length()) {
                val o = dailyReports.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.dailyReportDao().insert(
                    DailyReportEntity(
                        projectId = mappedProject,
                        dateShamsi = o.optString("dateShamsi"),
                        executionArea = o.optString("executionArea"),
                        dailyPipeMeterage = o.optDouble("dailyPipeMeterage", 0.0),
                        weldCount = o.optInt("weldCount", 0),
                        fittingCount = o.optInt("fittingCount", 0),
                        riserCount = o.optInt("riserCount", 0),
                        liveGasRiserCount = o.optInt("liveGasRiserCount", 0),
                        excavationCount = o.optInt("excavationCount", 0),
                        progressPercent = o.optDouble("progressPercent", 0.0),
                        surveyorName = o.optString("surveyorName"),
                        supervisorName = o.optString("supervisorName"),
                        workStatus = o.optString("workStatus"),
                        executionIssues = o.optString("executionIssues"),
                        description = o.optString("description"),
                        photoUrisJoined = o.optString("photoUrisJoined"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until discrepancies.length()) {
                val o = discrepancies.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.discrepancyDao().insert(
                    DiscrepancyEntity(
                        projectId = mappedProject,
                        title = o.optString("title"),
                        category = o.optString("category"),
                        referenceCode = o.optString("referenceCode"),
                        approvedSpec = o.optString("approvedSpec"),
                        actualExecutedSpec = o.optString("actualExecutedSpec"),
                        streetOrLocation = o.optString("streetOrLocation"),
                        severity = o.optString("severity"),
                        status = o.optString("status"),
                        description = o.optString("description"),
                        dateShamsi = o.optString("dateShamsi"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until sketches.length()) {
                val o = sketches.getJSONObject(i)
                val mappedProject = projectIdMap[o.getLong("projectId")] ?: continue
                db.sketchDao().insert(
                    SketchDocumentEntity(
                        projectId = mappedProject,
                        title = o.optString("title"),
                        scaleText = o.optString("scaleText", "1:200"),
                        streetName = o.optString("streetName"),
                        alleyName = o.optString("alleyName"),
                        northAngleDeg = o.optDouble("northAngleDeg", 0.0).toFloat(),
                        technicalNotes = o.optString("technicalNotes"),
                        elementsJson = o.optString("elementsJson", "[]"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            db.auditLogDao().insert(
                AuditLogEntity(
                    projectId = 0L,
                    actionType = "بازیابی",
                    entityType = "نسخه پشتیبان",
                    entitySummary = "${projects.length()} پروژه بازیابی شد",
                    actorName = actorName,
                    actorRole = actorRole,
                    timestampShamsi = ShamsiDateUtils.nowTimestampShamsi()
                )
            )
        }

        BackupRestoreSummary(
            projectsCount = projects.length(),
            pipelinesCount = pipelines.length(),
            weldsCount = welds.length(),
            risersCount = risers.length(),
            sketchesCount = sketches.length()
        )
    }

    private fun putNullableDouble(obj: JSONObject, key: String, value: Double?) {
        if (value != null) obj.put(key, value)
    }

    private fun optNullableDouble(obj: JSONObject, key: String): Double? {
        return if (obj.has(key) && !obj.isNull(key)) obj.optDouble(key) else null
    }
}
