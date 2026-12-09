package com.ansk98.bottled.ui.introduction

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntroductionCompletionTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("introduction", Context.MODE_PRIVATE).edit().clear().commit()
        context.deleteDatabase(BOTTLED_DATABASE_NAME)
    }

    @Test
    fun freshInstall_requiresIntroductionUntilCompleted() {
        assertTrue(IntroductionCompletion(context).isRequired())
        assertFalse(context.getDatabasePath(BOTTLED_DATABASE_NAME).exists())
        assertTrue(IntroductionCompletion(context).complete())
        assertFalse(IntroductionCompletion(context).isRequired())
    }

    @Test
    fun existingInstallation_doesNotShowIntroductionEvenWithEmptyDatabase() {
        context.openOrCreateDatabase(BOTTLED_DATABASE_NAME, Context.MODE_PRIVATE, null).close()
        assertFalse(IntroductionCompletion(context).isRequired())
    }
}
