package com.example.data

import com.example.model.ActiveRunState
import com.example.model.GameTuningConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TokenSpireRepository(private val dao: TokenSpireDao) {

    val activeRunFlow: Flow<ActiveRunState?> = dao.observeActiveRun().map { entity ->
        entity?.stateJson?.let { ActiveRunState.fromJsonString(it) }
    }

    val metaProgressFlow: Flow<MetaProgressEntity> = dao.observeMetaProgress().map { entity ->
        entity ?: MetaProgressEntity()
    }

    val topRunsFlow: Flow<List<RunHistoryEntity>> = dao.observeTopRuns()

    val tuningConfigFlow: Flow<GameTuningConfig> = dao.observeDebugTuning().map { entity ->
        GameTuningConfig.fromJsonString(entity?.tuningJson)
    }

    suspend fun saveActiveRun(state: ActiveRunState) {
        dao.saveActiveRun(ActiveRunEntity(slotId = 1, stateJson = state.toJsonString()))
    }

    suspend fun clearActiveRun() {
        dao.clearActiveRun()
    }

    suspend fun saveMetaProgress(meta: MetaProgressEntity) {
        dao.saveMetaProgress(meta)
    }

    suspend fun recordCompletedRun(entry: RunHistoryEntity) {
        dao.insertRunHistory(entry)
    }

    suspend fun saveTuningConfig(config: GameTuningConfig) {
        dao.saveDebugTuning(DebugTuningEntity(id = 1, tuningJson = config.toJsonString()))
    }
}
