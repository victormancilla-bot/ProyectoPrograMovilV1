package bo.edu.ucb.encuentra.core.data.photos

import okio.FileSystem

actual fun platformFileSystem(): FileSystem = FileSystem.SYSTEM
