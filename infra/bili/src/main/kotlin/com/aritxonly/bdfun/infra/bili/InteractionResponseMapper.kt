package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.TripleResult
import com.aritxonly.bdfun.core.domain.VideoActionRelation
import org.json.JSONObject

internal fun parseTripleResult(data: JSONObject) = TripleResult(
    data.optBoolean("like"), data.optBoolean("coin"), data.optBoolean("fav"),
    data.optInt("multiply", 0).coerceIn(0, 2),
)

internal fun parseVideoActionRelation(data: JSONObject): VideoActionRelation {
    require(data.has("like") && data.has("coin") && data.has("favorite") && data.has("dislike")) { "互动状态不完整" }
    return VideoActionRelation(data.optBoolean("like"), data.optInt("coin") > 0,
        data.optBoolean("favorite"), data.optBoolean("dislike"),
        if (data.has("season_fav") && !data.isNull("season_fav")) data.optBoolean("season_fav") else null)
}
