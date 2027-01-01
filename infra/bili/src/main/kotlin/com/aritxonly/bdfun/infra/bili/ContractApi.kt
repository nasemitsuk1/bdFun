package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.model.user.ContractLayer
import com.aritxonly.bdfun.core.model.user.ContractSignResult
import com.aritxonly.bdfun.infra.bili.mapper.mapContractLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 原始粉丝（契约者）接口，参数与官方 9.26.0 主页 H5 一致：
 * layer_info 拉签订浮层，add_contract 表单签订（投 10 硬币）。
 */
internal suspend fun BiliApiContext.contractLayer(mid: Long): ContractLayer =
    withContext(Dispatchers.IO) {
        if (csrf.isBlank()) throw BiliException(-101, "请先登录")
        mapContractLayer(dataRequest(
            "/x/v1/contract/layer_info",
            mapOf("up_mid" to mid.toString(), "source" to "1"),
            referer = "https://space.bilibili.com/$mid",
        ))
    }

internal suspend fun BiliApiContext.addContract(mid: Long): ContractSignResult =
    withContext(Dispatchers.IO) {
        if (csrf.isBlank() || this@addContract.mid == 0L) throw BiliException(-101, "请先登录")
        val root = rawRequest(
            "/x/v1/contract/add_contract",
            mapOf(
                "aid" to "0",
                "mid" to this@addContract.mid.toString(),
                "source" to "1",
                "up_mid" to mid.toString(),
                "csrf" to csrf,
            ),
            method = "POST",
        )
        // 官方 H5 把 158001 列为成功码（已是契约者），但它不等于本次新签约成功。
        val code = root.optInt("code", 0)
        contractSignResultForCode(code)
            ?: throw BiliException(code, apiMessage(code, root.optString("message")))
    }

internal fun contractSignResultForCode(code: Int): ContractSignResult? = when (code) {
    0 -> ContractSignResult.Signed
    158001 -> ContractSignResult.AlreadySigned
    else -> null
}
