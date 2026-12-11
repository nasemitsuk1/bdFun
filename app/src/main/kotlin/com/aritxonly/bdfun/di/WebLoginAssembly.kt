package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.feature.login.application.WebLoginStateHolder
import com.aritxonly.bdfun.infra.bili.BiliWebLoginRepository

internal fun createWebLoginController(): WebLoginStateHolder =
    WebLoginStateHolder(BiliWebLoginRepository(AppGraph.api)::complete)
