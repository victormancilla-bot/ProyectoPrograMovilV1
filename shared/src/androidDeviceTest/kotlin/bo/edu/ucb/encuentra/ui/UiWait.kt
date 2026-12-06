package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onAllNodesWithText

/** ¿Ya hay en pantalla un nodo con ese texto? (para esperar a que el ViewModel cargue). */
fun ComposeContentTestRule.onAllNodesWithTagOrText(text: String): Boolean =
    onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

/** Hace scroll hasta el nodo si está dentro de algo que se desplaza; si no, lo deja igual. */
fun androidx.compose.ui.test.SemanticsNodeInteraction.scrollIfNeeded(): androidx.compose.ui.test.SemanticsNodeInteraction {
    runCatching { performScrollTo() }
    return this
}
