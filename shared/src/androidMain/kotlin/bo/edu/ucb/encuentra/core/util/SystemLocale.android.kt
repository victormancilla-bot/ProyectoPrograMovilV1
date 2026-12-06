package bo.edu.ucb.encuentra.core.util

import java.util.Locale

actual fun currentSystemLanguage(): String = Locale.getDefault().language
