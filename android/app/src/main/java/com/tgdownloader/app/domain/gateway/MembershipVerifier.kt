package com.tgdownloader.app.domain.gateway

import com.tgdownloader.app.domain.model.MembershipCheckResult

/**
 * 由 TDLib 适配层实现。必须查询当前登录用户是否仍是产品指定群组的成员。
 *
 * 登录成功后强制调用一次；提交任务时仅在缓存过期后调用，避免频繁请求。
 */
interface MembershipVerifier {
    suspend fun verify(userId: Long): MembershipCheckResult
}
