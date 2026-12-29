package com.aritxonly.bdfun.core.domain

interface MembershipRepository {
    fun cached(mid: Long): Boolean?
    suspend fun isVip(mid: Long): Boolean?
}
