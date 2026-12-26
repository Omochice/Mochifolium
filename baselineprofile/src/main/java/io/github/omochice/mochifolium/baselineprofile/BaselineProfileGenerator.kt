package io.github.omochice.mochifolium.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code run at startup so it is compiled ahead of time on install.
 *
 * Opening a book is not covered, because adding one requires the system file picker, which this
 * test cannot drive reliably.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = "io.github.omochice.mochifolium") {
            pressHome()
            startActivityAndWait()
        }
}
