package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.photos.PhotoDto
import bo.edu.ucb.encuentra.core.data.photos.PhotoUploadSync
import bo.edu.ucb.encuentra.core.data.photos.bytes
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.domain.repository.PhotoRedactor
import bo.edu.ucb.encuentra.core.domain.repository.RedactedPhoto
import bo.edu.ucb.encuentra.core.domain.repository.SensitiveRegions
import bo.edu.ucb.encuentra.core.domain.repository.TextRegion
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.matching.foundItem
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val encargada = mateo.copy(id = "uid-ana", role = Role.STAFF)

private object PlainCodec : PhotoCodec {
    override val cacheDir = "/cache"
    override suspend fun encode(localUri: String, maxSide: Int, quality: Int) = "original@$maxSide".encodeToByteArray()
}

private class FakeRedactor(private val fail: Boolean = false) : PhotoRedactor {
    var calls = 0
    override suspend fun redact(localUri: String, maxSide: Int, quality: Int): RedactedPhoto? {
        calls++
        if (fail) error("OCR no disponible")
        return RedactedPhoto("difuminada@$maxSide".encodeToByteArray(), blurredRegions = 1)
    }
}

class PhotoPrivacyTest {

    private val items = FakeTable<FoundItemEntity>(emptyList()) { it.id }
    private val reports = FakeTable<LostReportEntity>(emptyList()) { it.id }
    private val originals = FakeRemote<PhotoDto>()
    private val thumbs = FakeRemote<PhotoDto>()

    private fun TestScope.upload(redactor: PhotoRedactor, vararg rows: FoundItemEntity) {
        items.upsert(rows.toList())
        val auth = FakeRemoteAuth().apply { uid = encargada.id }
        val sync = PhotoUploadSync(items.table, reports.table, PlainCodec, FakePhotoFiles(), auth, originals, thumbs, FakeRemote(), redactor = redactor)
        backgroundScope.launch { sync.syncWhileSignedIn(encargada) }
        runCurrent()
    }

    private fun item(id: String, sub: Subcategory = Subcategory.BILLETERA) =
        foundItem(id = id, subcategory = sub).toEntity().copy(registeredBy = encargada.id, photoUrls = listOf("file:///$id.jpg"))

    @Test
    fun onlyLinesWithSensitiveDataAreBlurredWithAMargin() {
        val lines = listOf(
            TextRegion("CASIO fx-991", 0, 0, 100, 20),
            TextRegion("CI 6543210 LP", 10, 40, 120, 60),
            TextRegion("4111 1111 1111 1111", 10, 80, 200, 100),
            TextRegion("CÉDULA DE IDENTIDAD", 10, 120, 200, 140)
        )
        val blurred = SensitiveRegions.select(lines)
        assertEquals(listOf("CI 6543210 LP", "4111 1111 1111 1111", "CÉDULA DE IDENTIDAD"), blurred.map { it.text })
        assertEquals(10 - SensitiveRegions.MARGIN, blurred.first().left)
    }

    @Test
    fun thePublicThumbnailIsTheBlurredOneAndTheOriginalStaysPrivate() = runTest {
        upload(FakeRedactor(), item("fi-1"))
        assertEquals("difuminada@320", thumbs.docs.value.getValue("fi-1").bytes()?.decodeToString())
        assertEquals("original@1024", originals.docs.value.getValue("fi-1-0").bytes()?.decodeToString())
    }

    @Test
    fun documentsNeverGetAPublicThumbnail() = runTest {
        val redactor = FakeRedactor()
        upload(redactor, item("fi-ci", Subcategory.CEDULA), item("fi-tarjeta", Subcategory.TARJETA_BANCARIA))
        assertTrue(thumbs.pushes.isEmpty())
        assertEquals(0, redactor.calls)
        assertEquals(listOf("fi-ci-0", "fi-tarjeta-0"), originals.pushes.sorted())
    }

    @Test
    fun ifTheDetectorFailsNoUnreviewedPhotoIsPublished() = runTest {
        upload(FakeRedactor(fail = true), item("fi-1"))
        assertTrue(thumbs.pushes.isEmpty())
        assertEquals(listOf("fi-1-0"), originals.pushes)
    }
}
