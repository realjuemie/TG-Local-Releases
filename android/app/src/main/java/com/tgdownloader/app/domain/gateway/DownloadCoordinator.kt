package com.tgdownloader.app.domain.gateway

import com.tgdownloader.app.domain.model.DownloadSource
import com.tgdownloader.app.domain.model.DownloadTask
import kotlinx.coroutines.flow.StateFlow

interface DownloadCoordinator {
    val tasks: StateFlow<List<DownloadTask>>

    suspend fun enqueueLink(link: String, source: DownloadSource): String
    suspend fun pause(taskId: String)
    suspend fun resume(taskId: String)
    suspend fun cancel(taskId: String)
    suspend fun retry(taskId: String)
    suspend fun delete(taskIds: Set<String>, deleteLocalFiles: Boolean)
}
