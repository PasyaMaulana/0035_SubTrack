package com.example.subtrack

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.subtrack.util.contactError
import com.example.subtrack.util.personNameError
import com.example.subtrack.view.components.DateField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// DatePicker hanya bisa memilih tanggal di dalam batas
class DateFieldTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var value by mutableStateOf("")

    private fun open(initial: String) {
        value = initial
        rule.setContent {
            DateField(
                value = value,
                onValueChange = { value = it },
                labelRes = R.string.label_payment_date,
                minDate = LocalDate.of(2026, 12, 5),
                maxDate = LocalDate.of(2026, 12, 20)
            )
        }
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.cd_pick_date)).performClick()
    }

    private fun day(number: String) = rule.onNode(hasText(number, substring = true) and hasClickAction())

    private val okButton get() = rule.onNodeWithText(rule.activity.getString(R.string.btn_ok))

    @Test
    fun datesOutsideLimit_cannotBeSelected() {
        open("2026-12-10")
        day(" 4, 2026").assertIsNotEnabled()
        day(" 5, 2026").assertIsEnabled()
        day(" 20, 2026").assertIsEnabled()
        day(" 21, 2026").assertIsNotEnabled()
        day(" 20, 2026").performClick()
        okButton.performClick()
        rule.runOnIdle { assertEquals("2026-12-20", value) }
    }

    // Nilai lama jauh di luar batas tidak membuat dialog crash dan tidak ikut terpilih
    @Test
    fun oldValueOutsideLimit_opensNearestMonthWithoutSelection() {
        open("1995-03-01")
        day(" 5, 2026").assertIsEnabled()
        okButton.assertIsNotEnabled()
    }

    // Regex Android memakai mesin ICU, berbeda dengan unit test di JVM
    @Test
    fun validationRegex_worksOnAndroid() {
        fun name(text: String) =
            personNameError(text, 3..50, R.string.error_name_too_short, R.string.error_name_too_long)
        assertNull(name("Nur'aini"))
        assertEquals(R.string.error_name_invalid_characters, name("@ndi"))
        assertNull(contactError("+62 812-3456-7890"))
        assertEquals(R.string.error_invalid_contact, contactError("08123"))
    }
}
