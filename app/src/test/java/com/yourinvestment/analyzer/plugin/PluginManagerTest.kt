package com.yourinvestment.analyzer.plugin

import com.yourinvestment.analyzer.plugin.base.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever

/**
 * Test for PluginManager
 */
@ExperimentalCoroutinesApi
class PluginManagerTest {
    
    private lateinit var pluginManager: PluginManager
    
    @Mock
    private lateinit var mockPlugin: Plugin
    
    @Mock
    private lateinit var mockContentSourcePlugin: ContentSourcePlugin
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        pluginManager = PluginManager()
    }
    
    @Test
    fun `registerPlugin should add plugin to registry`() = runTest {
        // Given
        whenever(mockPlugin.id).thenReturn("test-plugin")
        whenever(mockPlugin.name).thenReturn("Test Plugin")
        whenever(mockPlugin.version).thenReturn("1.0.0")
        whenever(mockPlugin.capabilities).thenReturn(setOf(PluginCapability.CONTENT_FETCH))
        
        // When
        pluginManager.registerPlugin(mockPlugin)
        
        // Then
        val plugins = pluginManager.getAllPlugins().first()
        assertEquals(1, plugins.size)
        assertEquals("test-plugin", plugins[0].id)
    }
    
    @Test
    fun `getPluginsWithCapability should return matching plugins`() = runTest {
        // Given
        whenever(mockContentSourcePlugin.id).thenReturn("content-plugin")
        whenever(mockContentSourcePlugin.name).thenReturn("Content Plugin")
        whenever(mockContentSourcePlugin.version).thenReturn("1.0.0")
        whenever(mockContentSourcePlugin.capabilities).thenReturn(
            setOf(PluginCapability.CONTENT_FETCH, PluginCapability.TRANSCRIPTION)
        )
        
        pluginManager.registerPlugin(mockContentSourcePlugin)
        
        // When
        val contentPlugins = pluginManager.getPluginsWithCapability(PluginCapability.CONTENT_FETCH)
        val transcriptionPlugins = pluginManager.getPluginsWithCapability(PluginCapability.TRANSCRIPTION)
        val analysisPlugins = pluginManager.getPluginsWithCapability(PluginCapability.ANALYSIS)
        
        // Then
        assertEquals(1, contentPlugins.size)
        assertEquals(1, transcriptionPlugins.size)
        assertEquals(0, analysisPlugins.size)
    }
    
    @Test
    fun `enablePlugin should update plugin state`() = runTest {
        // Given
        whenever(mockPlugin.id).thenReturn("test-plugin")
        whenever(mockPlugin.name).thenReturn("Test Plugin")
        whenever(mockPlugin.version).thenReturn("1.0.0")
        whenever(mockPlugin.capabilities).thenReturn(setOf(PluginCapability.CONTENT_FETCH))
        
        pluginManager.registerPlugin(mockPlugin)
        
        // When
        pluginManager.disablePlugin("test-plugin")
        val disabledPlugins = pluginManager.getEnabledPlugins().first()
        
        pluginManager.enablePlugin("test-plugin")
        val enabledPlugins = pluginManager.getEnabledPlugins().first()
        
        // Then
        assertEquals(0, disabledPlugins.size)
        assertEquals(1, enabledPlugins.size)
    }
    
    @Test
    fun `unregisterPlugin should remove plugin from registry`() = runTest {
        // Given
        whenever(mockPlugin.id).thenReturn("test-plugin")
        whenever(mockPlugin.name).thenReturn("Test Plugin")
        whenever(mockPlugin.version).thenReturn("1.0.0")
        whenever(mockPlugin.capabilities).thenReturn(setOf(PluginCapability.CONTENT_FETCH))
        
        pluginManager.registerPlugin(mockPlugin)
        
        // When
        pluginManager.unregisterPlugin("test-plugin")
        
        // Then
        val plugins = pluginManager.getAllPlugins().first()
        assertEquals(0, plugins.size)
    }
    
    @Test
    fun `getPluginById should return correct plugin`() = runTest {
        // Given
        whenever(mockPlugin.id).thenReturn("test-plugin")
        whenever(mockPlugin.name).thenReturn("Test Plugin")
        whenever(mockPlugin.version).thenReturn("1.0.0")
        whenever(mockPlugin.capabilities).thenReturn(setOf(PluginCapability.CONTENT_FETCH))
        
        pluginManager.registerPlugin(mockPlugin)
        
        // When
        val plugin = pluginManager.getPluginById("test-plugin")
        val notFound = pluginManager.getPluginById("non-existent")
        
        // Then
        assertNotNull(plugin)
        assertEquals("test-plugin", plugin?.id)
        assertNull(notFound)
    }
}