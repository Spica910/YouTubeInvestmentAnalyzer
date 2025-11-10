package com.yourinvestment.analyzer.analysis

import com.yourinvestment.analyzer.analysis.engine.GeminiAnalysisEngine
import com.yourinvestment.analyzer.plugin.base.AnalysisInput
import com.yourinvestment.analyzer.plugin.base.AnalysisType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Test for GeminiAnalysisEngine
 */
@ExperimentalCoroutinesApi
class GeminiAnalysisEngineTest {
    
    private lateinit var geminiEngine: GeminiAnalysisEngine
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        geminiEngine = GeminiAnalysisEngine("test-api-key")
    }
    
    @Test
    fun `analyze should return valid output for summary type`() = runTest {
        // Given
        val input = AnalysisInput(
            text = "This is a test investment content about stocks rising.",
            type = AnalysisType.SUMMARY,
            contentId = "test-content-1",
            metadata = mapOf("source" to "test")
        )
        
        // When
        val output = geminiEngine.analyze(input)
        
        // Then
        assertNotNull(output)
        assertEquals(AnalysisType.SUMMARY, output.type)
        assertEquals("test-content-1", output.contentId)
        assertTrue(output.confidence > 0)
    }
    
    @Test
    fun `batchAnalyze should process multiple inputs`() = runTest {
        // Given
        val inputs = listOf(
            AnalysisInput(
                text = "Stock market is bullish today",
                type = AnalysisType.SENTIMENT,
                contentId = "content-1"
            ),
            AnalysisInput(
                text = "Economic indicators show growth",
                type = AnalysisType.FACT_CHECK,
                contentId = "content-2"
            ),
            AnalysisInput(
                text = "Investment recommendation for tech stocks",
                type = AnalysisType.INVESTMENT_INSIGHTS,
                contentId = "content-3"
            )
        )
        
        // When
        val outputs = geminiEngine.batchAnalyze(inputs)
        
        // Then
        assertEquals(3, outputs.size)
        assertEquals("content-1", outputs[0].contentId)
        assertEquals("content-2", outputs[1].contentId)
        assertEquals("content-3", outputs[2].contentId)
    }
    
    @Test
    fun `getSupportedTypes should return all analysis types`() {
        // When
        val supportedTypes = geminiEngine.getSupportedTypes()
        
        // Then
        assertTrue(supportedTypes.contains(AnalysisType.SUMMARY))
        assertTrue(supportedTypes.contains(AnalysisType.SENTIMENT))
        assertTrue(supportedTypes.contains(AnalysisType.FACT_CHECK))
        assertTrue(supportedTypes.contains(AnalysisType.INVESTMENT_INSIGHTS))
        assertTrue(supportedTypes.contains(AnalysisType.RISK_ASSESSMENT))
    }
    
    @Test
    fun `analyze should handle empty text input`() = runTest {
        // Given
        val input = AnalysisInput(
            text = "",
            type = AnalysisType.SUMMARY,
            contentId = "empty-content"
        )
        
        // When
        val output = geminiEngine.analyze(input)
        
        // Then
        assertNotNull(output)
        assertEquals(0.0, output.confidence, 0.01)
    }
    
    @Test
    fun `analyze should include metadata in output`() = runTest {
        // Given
        val metadata = mapOf(
            "source" to "YouTube",
            "channel" to "Test Channel",
            "duration" to "600"
        )
        
        val input = AnalysisInput(
            text = "Investment analysis content",
            type = AnalysisType.INVESTMENT_INSIGHTS,
            contentId = "meta-content",
            metadata = metadata
        )
        
        // When
        val output = geminiEngine.analyze(input)
        
        // Then
        assertNotNull(output.metadata)
        assertTrue(output.metadata.containsKey("processingTime"))
    }
}