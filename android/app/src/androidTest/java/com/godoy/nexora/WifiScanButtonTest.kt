package com.godoy.nexora

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isClickable
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import org.hamcrest.Matchers.allOf
import org.junit.Test

class WifiScanButtonTest {
    @Test
    fun wifiScanButtonIsVisibleAndClickable() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.wifiScanButton))
                .check(matches(allOf(isDisplayed(), isClickable())))
                .perform(click())
        }
    }
}
