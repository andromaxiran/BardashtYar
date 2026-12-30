package com.example

import com.example.data.ProjectSnapshotBundle
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.WeldEntity
import com.example.reports.ExcelXlsxGenerator
import com.example.reports.ReportFilter
import com.example.util.GeoUtmConverter
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class GasCoreUnitTest {

    @Test
    fun shamsiNowruzConversion_isAccurate() {
        // 2026-03-21 is 1405/01/01
        val nowruz1405 = ShamsiDateUtils.gregorianToShamsi(2026, 3, 21)
        assertEquals(1405, nowruz1405.year)
        assertEquals(1, nowruz1405.month)
        assertEquals(1, nowruz1405.day)
        assertEquals("1405/01/01", nowruz1405.toIsoString())
    }

    @Test
    fun wgs84ToUtm_tehranZone39N() {
        val utm = GeoUtmConverter.latLonToUtm(35.6892, 51.3890)
        assertEquals(39, utm.zone)
        assertEquals("N", utm.hemisphere)
        assertTrue(utm.easting in 530000.0..540000.0)
        assertTrue(utm.northing in 3945000.0..3955000.0)
    }

    @Test
    fun excelGenerator_createsValid12SheetXlsx() = runTest {
        val project = ProjectEntity(
            id = 1L,
            name = "شبکه‌گذاری بلوار امام",
            contractNumber = "G-1405-12",
            agreementNumber = "P-90",
            contractorCompany = "پارس گاز",
            employer = "شرکت گاز استان",
            gasRegion = "منطقه ۲",
            supervisorName = "مهندس رضایی",
            siteManagerName = "مهندس کریمی",
            surveyorName = "علی محمدی",
            startDateShamsi = "1405/01/15",
            endDateShamsi = "",
            geographicArea = "منطقه ۲",
            projectType = "شبکه‌گذاری"
        )
        val bundle = ProjectSnapshotBundle(
            project = project,
            pipelines = listOf(
                PipelineEntity(
                    projectId = 1L, lineId = "L-01", segmentNumber = "1",
                    pipeType = "پلی‌اتیلن", diameter = "63 mm", thickness = "5.8 mm",
                    networkPressure = "60 PSI", material = "PE100", standard = "IGS-M-PL-014",
                    batchNumber = "B-42", executedLength = 48.5, cumulativeMeterage = 48.5,
                    burialDepth = 1.1, trenchWidth = 0.6, executionDateShamsi = "1405/02/01",
                    streetName = "بلوار امام", alleyName = "کوچه بهار",
                    routeFromA = "A1", routeToB = "A2",
                    contractorName = "پارس گاز", executionStatus = "لوله‌گذاری شده"
                )
            ),
            welds = listOf(
                WeldEntity(
                    projectId = 1L, weldNumber = "W-1", segmentOneNumber = "1",
                    segmentTwoNumber = "2", weldType = "الکتروفیوژن", jointType = "بوشنی",
                    diameter = "63 mm", welderName = "حسین کاظمی", welderCode = "WC-10",
                    weldDateShamsi = "1405/02/01", weldTime = "10:30",
                    weldingMachine = "ریتمو", machineNumber = "M-4",
                    weldingMethod = "الکتروفیوژن", status = "تأییدشده",
                    testResult = "قبول", qcReportNumber = "QC-101"
                )
            ),
            welders = emptyList(),
            fittings = emptyList(),
            risers = listOf(
                RiserEntity(
                    projectId = 1L, riserNumber = "R-1", subscriptionNumber = "10023",
                    fileNumber = "F-9", ownerFirstName = "رضا", ownerLastName = "احمدی",
                    fullAddress = "بلوار امام پلاک ۱۲", streetName = "بلوار امام", alleyName = "کوچه بهار",
                    buildingPlaque = "12", phoneNumber = "09120000000", propertyType = "مسکونی",
                    riserDiameter = "25 mm", pipeMaterial = "فولادی", executedLength = 4.0,
                    mainLineConnectionPoint = "A1", connectionWeldNumber = "W-1",
                    connectionType = "انشعاب‌گیر", distanceFromCurbOrWall = "1.2م از جدول",
                    executionDateShamsi = "1405/02/02", contractorName = "پارس گاز",
                    executorName = "تیم ۱", status = "گازدار"
                )
            ),
            dailyReports = emptyList(),
            discrepancies = emptyList(),
            sketches = emptyList()
        )
        val tmpFile = File.createTempFile("test_workbook", ".xlsx")
        try {
            ExcelXlsxGenerator().generateProjectWorkbook(bundle, ReportFilter(projectId = 1L), tmpFile)
            assertTrue(tmpFile.exists() && tmpFile.length() > 500)
            ZipFile(tmpFile).use { zip ->
                for (i in 1..12) {
                    assertTrue("Missing sheet$i.xml", zip.getEntry("xl/worksheets/sheet$i.xml") != null)
                }
                assertTrue(zip.getEntry("xl/workbook.xml") != null)
                assertTrue(zip.getEntry("xl/styles.xml") != null)
            }
        } finally {
            tmpFile.delete()
        }
    }
}
