package bo.edu.ucb.encuentra.core.presentation

import okio.FileSystem

actual fun platformFileSystem(): FileSystem = FileSystem.SYSTEM
