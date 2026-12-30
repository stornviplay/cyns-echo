package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideHelperTest {

    @Test
    fun onboardingPages_haveExpectedCountAndNonBlankContent() {
        val pages = GuideContent.onboardingPages
        assertEquals(4, pages.size)
        pages.forEach { page ->
            assertTrue(page.badge.isNotBlank())
            assertTrue(page.title.isNotBlank())
            assertTrue(page.summary.isNotBlank())
            assertTrue(page.highlights.isNotEmpty())
            page.highlights.forEach { assertTrue(it.isNotBlank()) }
        }
    }

    @Test
    fun featureSections_coverCoreFeaturesWithNonBlankTips() {
        val sections = GuideContent.featureSections
        assertTrue(sections.size >= 5)
        sections.forEach { section ->
            assertTrue(section.category.isNotBlank())
            assertTrue(section.tips.isNotEmpty())
            section.tips.forEach { tip ->
                assertTrue(tip.title.isNotBlank())
                assertTrue(tip.description.isNotBlank())
            }
        }
    }
}
