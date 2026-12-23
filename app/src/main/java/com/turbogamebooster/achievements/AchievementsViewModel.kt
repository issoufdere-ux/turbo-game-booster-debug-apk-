package com.turbogamebooster.achievements

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbogamebooster.tgb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AchievementUiItem(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val integrityValid: Boolean
)

class AchievementsViewModel(application: Application) : AndroidViewModel(application) {

    private val _items = MutableStateFlow(buildItems(emptyList()))
    val items: StateFlow<List<AchievementUiItem>> = _items.asStateFlow()

    init {
        viewModelScope.launch {
            application.tgb().database.achievementsDao().observeAll().collect { entities ->
                _items.value = buildItems(entities)
            }
        }
    }

    private fun buildItems(entities: List<AchievementEntity>): List<AchievementUiItem> {
        val byId = entities.associateBy { it.id }
        return AchievementCatalog.DEFAULTS.map { (id, title, description) ->
            val entity = byId[id]
            AchievementUiItem(
                id = id,
                title = title,
                description = description,
                unlocked = entity != null,
                integrityValid = entity?.let { SaveIntegrity.isValid(it) } ?: true
            )
        }
    }
}
