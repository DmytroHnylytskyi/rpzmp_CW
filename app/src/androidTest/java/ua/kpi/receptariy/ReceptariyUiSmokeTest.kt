package ua.kpi.receptariy

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Інструментальний UI-тест основної навігації та ключових екранів на реальному пристрої Android. */
@RunWith(AndroidJUnit4::class)
class ReceptariyUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainNavigationAndCoreScreensRenderCorrectly() {
        composeRule.onNodeWithText("Рецептарій").assertIsDisplayed()
        composeRule.onNodeWithText("Категорії страв").assertIsDisplayed()

        composeRule.onNode(hasText("Пошук") and isSelectable()).performClick()
        composeRule.onNodeWithText("Фільтри").assertIsDisplayed()

        composeRule.onNode(hasText("Книга") and isSelectable()).performClick()
        composeRule.onNodeWithText("Новий рецепт").assertIsDisplayed()
        composeRule.onNode(hasText("Нотатки", substring = true) and isSelectable()).performClick()

        composeRule.onNode(hasText("Таймери") and isSelectable()).performClick()
        composeRule.onNodeWithText("Швидкі пресети").assertIsDisplayed()

        composeRule.onNode(hasText("Профіль") and isSelectable()).performClick()
        composeRule.onNodeWithText("Синхронізація із сервером Ktor").assertIsDisplayed()
    }
}
