package com.yourinvestment.analyzer.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yourinvestment.analyzer.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI test for ResponsiveMainScreen
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ResponsiveMainScreenTest {
    
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)
    
    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()
    
    @Before
    fun setup() {
        hiltRule.inject()
    }
    
    @Test
    fun mainScreen_displaysBottomNavigationOnPhone() {
        // Check if bottom navigation is displayed
        composeTestRule.onNodeWithTag("bottom_navigation")
            .assertExists()
            .assertIsDisplayed()
        
        // Check navigation items
        composeTestRule.onNodeWithText("홈")
            .assertExists()
            .assertIsDisplayed()
        
        composeTestRule.onNodeWithText("채널")
            .assertExists()
            .assertIsDisplayed()
        
        composeTestRule.onNodeWithText("분석")
            .assertExists()
            .assertIsDisplayed()
        
        composeTestRule.onNodeWithText("포트폴리오")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun navigation_clickingBottomNavItem_navigatesToScreen() {
        // Click on Channels
        composeTestRule.onNodeWithText("채널")
            .performClick()
        
        // Verify navigation
        composeTestRule.onNodeWithText("YouTube 채널")
            .assertExists()
        
        // Click on Analysis
        composeTestRule.onNodeWithText("분석")
            .performClick()
        
        // Verify navigation
        composeTestRule.onNodeWithText("분석 결과")
            .assertExists()
    }
    
    @Test
    fun homeScreen_displaysDailyReport() {
        // Navigate to home
        composeTestRule.onNodeWithText("홈")
            .performClick()
        
        // Check if daily report card exists
        composeTestRule.onNodeWithText("일일 리포트")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun channelsScreen_displayAddChannelButton() {
        // Navigate to channels
        composeTestRule.onNodeWithText("채널")
            .performClick()
        
        // Check if add button exists
        composeTestRule.onNodeWithContentDescription("채널 추가")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun analysisScreen_displaysAnalysisResults() {
        // Navigate to analysis
        composeTestRule.onNodeWithText("분석")
            .performClick()
        
        // Check if analysis content exists
        composeTestRule.onNodeWithText("분석 결과")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun portfolioScreen_displaysPortfolioSummary() {
        // Navigate to portfolio
        composeTestRule.onNodeWithText("포트폴리오")
            .performClick()
        
        // Check if portfolio content exists
        composeTestRule.onNodeWithText("포트폴리오")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun settingsScreen_displaysSettings() {
        // Navigate to settings
        composeTestRule.onNodeWithText("설정")
            .performClick()
        
        // Check if settings content exists
        composeTestRule.onNodeWithText("설정")
            .assertExists()
            .assertIsDisplayed()
    }
    
    @Test
    fun addChannelDialog_displaysCorrectly() {
        // Navigate to channels
        composeTestRule.onNodeWithText("채널")
            .performClick()
        
        // Click add button
        composeTestRule.onNodeWithContentDescription("채널 추가")
            .performClick()
        
        // Check dialog components
        composeTestRule.onNodeWithText("채널 추가")
            .assertExists()
        
        composeTestRule.onNodeWithText("채널 ID")
            .assertExists()
        
        composeTestRule.onNodeWithText("추가")
            .assertExists()
        
        composeTestRule.onNodeWithText("취소")
            .assertExists()
    }
    
    @Test
    fun addChannelDialog_canBeDismissed() {
        // Navigate to channels
        composeTestRule.onNodeWithText("채널")
            .performClick()
        
        // Open dialog
        composeTestRule.onNodeWithContentDescription("채널 추가")
            .performClick()
        
        // Dismiss dialog
        composeTestRule.onNodeWithText("취소")
            .performClick()
        
        // Check dialog is dismissed
        composeTestRule.onNodeWithText("채널 추가")
            .assertDoesNotExist()
    }
}