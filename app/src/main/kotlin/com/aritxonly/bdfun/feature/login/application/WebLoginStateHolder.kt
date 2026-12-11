package com.aritxonly.bdfun.feature.login.application

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.model.user.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class WebLoginState(val verifying: Boolean = false, val error: String? = null)

internal class WebLoginStateHolder(
    private val completeSession: suspend (String) -> Outcome<UserProfile>,
) {
    private val mutable = MutableStateFlow(WebLoginState())
    val state = mutable.asStateFlow()

    suspend fun complete(cookieHeader: String): UserProfile? {
        if (state.value.verifying) return null
        mutable.value = WebLoginState(verifying = true)
        try {
            return when (val result = completeSession(cookieHeader)) {
                is Outcome.Success -> result.value
                is Outcome.Failure -> {
                    val message = if (result.error == AppError.LoginExpired) "请先在哔哩哔哩网页完成登录"
                        else result.error.messageOr("验证登录失败，请重试")
                    mutable.value = WebLoginState(error = message)
                    null
                }
            }
        } finally {
            if (mutable.value.verifying) mutable.value = WebLoginState()
        }
    }
}
