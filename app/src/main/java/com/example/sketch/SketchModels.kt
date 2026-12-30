package com.example.sketch

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SketchTool(val persianTitle: String) {
    SELECT("انتخاب و جابه‌جایی"),
    PIPE_LINE("خط لوله مستقیم"),
    ORTHO_LINE("خط افقی/عمودی"),
    POLYLINE("مسیر شکسته"),
    ANGLE("زاویه"),
    RISER("علمک"),
    TEE("سه‌راهی"),
    VALVE("شیر"),
    WELD("جوش"),
    FITTING("اتصال"),
    LANDMARK("نقطه ثابت / نشانه"),
    DIMENSION("فاصله از جدول/دیوار/ساختمان"),
    TEXT("متن آزاد / خیابان")
}

enum class SketchElementType {
    PIPE_LINE,
    POLYLINE,
    ANGLE_ARC,
    RISER_SYMBOL,
    TEE_SYMBOL,
    VALVE_SYMBOL,
    WELD_SYMBOL,
    FITTING_SYMBOL,
    LANDMARK_SYMBOL,
    DIMENSION_LINE,
    TEXT_LABEL
}

data class SketchPoint(val x: Float, val y: Float)

data class SketchElement(
    val id: String = UUID.randomUUID().toString(),
    val type: SketchElementType,
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val points: List<SketchPoint> = emptyList(),
    val label: String = "",
    val subLabel: String = "", // e.g., diameter, cumulative meterage, angle deg
    val distanceText: String = "", // distance from curb/wall/building
    val linkedEntityType: String = "", // PIPELINE, WELD, RISER, FITTING
    val linkedEntityId: Long = 0L,
    val colorHex: String = "#0F2A44",
    val strokeWidth: Float = 5f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("x1", x1.toDouble())
        put("y1", y1.toDouble())
        put("x2", x2.toDouble())
        put("y2", y2.toDouble())
        put("label", label)
        put("subLabel", subLabel)
        put("distanceText", distanceText)
        put("linkedEntityType", linkedEntityType)
        put("linkedEntityId", linkedEntityId)
        put("colorHex", colorHex)
        put("strokeWidth", strokeWidth.toDouble())
        val ptsArr = JSONArray()
        points.forEach { pt ->
            ptsArr.put(JSONObject().apply {
                put("x", pt.x.toDouble())
                put("y", pt.y.toDouble())
            })
        }
        put("points", ptsArr)
    }

    companion object {
        fun fromJson(obj: JSONObject): SketchElement {
            val ptsList = mutableListOf<SketchPoint>()
            val ptsArr = obj.optJSONArray("points")
            if (ptsArr != null) {
                for (i in 0 until ptsArr.length()) {
                    val p = ptsArr.getJSONObject(i)
                    ptsList.add(
                        SketchPoint(
                            x = p.optDouble("x", 0.0).toFloat(),
                            y = p.optDouble("y", 0.0).toFloat()
                        )
                    )
                }
            }
            val typeStr = obj.optString("type", SketchElementType.PIPE_LINE.name)
            val parsedType = runCatching { SketchElementType.valueOf(typeStr) }
                .getOrDefault(SketchElementType.PIPE_LINE)
            return SketchElement(
                id = obj.optString("id", UUID.randomUUID().toString()),
                type = parsedType,
                x1 = obj.optDouble("x1", 0.0).toFloat(),
                y1 = obj.optDouble("y1", 0.0).toFloat(),
                x2 = obj.optDouble("x2", 0.0).toFloat(),
                y2 = obj.optDouble("y2", 0.0).toFloat(),
                points = ptsList,
                label = obj.optString("label", ""),
                subLabel = obj.optString("subLabel", ""),
                distanceText = obj.optString("distanceText", ""),
                linkedEntityType = obj.optString("linkedEntityType", ""),
                linkedEntityId = obj.optLong("linkedEntityId", 0L),
                colorHex = obj.optString("colorHex", "#0F2A44"),
                strokeWidth = obj.optDouble("strokeWidth", 5.0).toFloat()
            )
        }
    }
}

object SketchSerializer {
    fun encode(elements: List<SketchElement>): String {
        val arr = JSONArray()
        elements.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }

    fun decode(json: String): List<SketchElement> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx -> SketchElement.fromJson(arr.getJSONObject(idx)) }
        }.getOrDefault(emptyList())
    }
}
