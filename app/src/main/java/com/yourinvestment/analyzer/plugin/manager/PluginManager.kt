package com.yourinvestment.analyzer.plugin

import com.yourinvestment.analyzer.plugin.base.Plugin
import com.yourinvestment.analyzer.plugin.base.PluginCapability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class PluginManager {
    private val plugins = mutableMapOf<String, PluginState>()
    private val _pluginsFlow = MutableStateFlow<Map<String, PluginState>>(emptyMap())
    
    fun registerPlugin(plugin: Plugin) {
        plugins[plugin.id] = PluginState(plugin, true)
        updateFlow()
    }
    
    fun unregisterPlugin(pluginId: String) {
        plugins.remove(pluginId)
        updateFlow()
    }
    
    fun enablePlugin(pluginId: String) {
        plugins[pluginId]?.let {
            plugins[pluginId] = it.copy(enabled = true)
            updateFlow()
        }
    }
    
    fun disablePlugin(pluginId: String) {
        plugins[pluginId]?.let {
            plugins[pluginId] = it.copy(enabled = false)
            updateFlow()
        }
    }
    
    fun getPluginById(pluginId: String): Plugin? {
        return plugins[pluginId]?.plugin
    }
    
    fun getAllPlugins(): Flow<List<Plugin>> {
        return _pluginsFlow.asStateFlow().map { it.values.map { state -> state.plugin } }
    }
    
    fun getEnabledPlugins(): Flow<List<Plugin>> {
        return _pluginsFlow.asStateFlow().map { 
            it.values.filter { state -> state.enabled }.map { state -> state.plugin }
        }
    }
    
    fun getPluginsWithCapability(capability: PluginCapability): List<Plugin> {
        return plugins.values
            .filter { it.enabled && it.plugin.capabilities.contains(capability) }
            .map { it.plugin }
    }
    
    private fun updateFlow() {
        _pluginsFlow.value = plugins.toMap()
    }
    
    private data class PluginState(
        val plugin: Plugin,
        val enabled: Boolean
    )
}