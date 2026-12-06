package bo.edu.ucb.encuentra.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import edu.ucb.ds.components.navigation.BottomNavBar
import edu.ucb.ds.components.navigation.BottomNavItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Q01 · Barra inferior del Design System: pestañas, badge y navegación. */
class BottomNavBarUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsTheTabsAndNavigates() {
        val clicked = mutableListOf<String>()
        rule.setScreen {
            BottomNavBar(
                items = listOf(
                    BottomNavItem("Inicio", Icons.Filled.Home, selected = true, onClick = { clicked += "Inicio" }),
                    BottomNavItem("Buscar", Icons.Filled.Search, selected = false, onClick = { clicked += "Buscar" }),
                    BottomNavItem("Perfil", Icons.Filled.Person, selected = false, onClick = { clicked += "Perfil" }, badgeCount = 2, badgeDescription = "2 sin leer")
                )
            )
        }
        rule.onNodeWithText("Inicio").assertIsDisplayed()
        rule.onNodeWithContentDescription("2 sin leer").assertIsDisplayed()
        rule.onNodeWithText("Buscar").performClick()
        rule.onNodeWithText("Perfil").performClick()
        assertEquals(listOf("Buscar", "Perfil"), clicked)
    }
}
