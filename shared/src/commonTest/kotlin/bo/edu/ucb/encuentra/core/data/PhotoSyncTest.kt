package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.photos.PhotoDto
import bo.edu.ucb.encuentra.core.data.photos.PhotoRef
import bo.edu.ucb.encuentra.core.data.photos.PhotoUploadSync
import bo.edu.ucb.encuentra.core.data.photos.RemotePhotoLoader
import bo.edu.ucb.encuentra.core.data.photos.bytes
import bo.edu.ucb.encuentra.core.data.photos.toPhotoData
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.data.remote.dto.toPublicDto
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.domain.repository.PhotoFiles
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.matching.foundItem
import bo.edu.ucb.encuentra.feature.matching.lostReport
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Códec de prueba: la "foto" son los bytes del tamaño pedido; las rutas con "rota" no se pueden leer. */
private class FakeCodec : PhotoCodec {
    override val cacheDir = "/cache"
    override suspend fun encode(localUri: String, maxSide: Int, quality: Int): ByteArray? =
        if ("rota" in localUri) null else "$localUri@$maxSide".encodeToByteArray()
}

internal class FakePhotoFiles : PhotoFiles {
    val stored = mutableMapOf<String, ByteArray>()
    override fun pathFor(key: String) = "/cache/$key.jpg"
    override fun exists(key: String) = key in stored
    override suspend fun read(key: String) = stored[key]
    override suspend fun write(key: String, bytes: ByteArray) {
        stored[key] = bytes
    }
}

private val encargada = mateo.copy(id = "uid-ana", role = Role.STAFF)
private val alumno = mateo.copy(id = "uid-mateo")

class PhotoSyncTest {

    private val items = FakeTable<FoundItemEntity>(emptyList()) { it.id }
    private val reports = FakeTable<LostReportEntity>(emptyList()) { it.id }
    private val files = FakePhotoFiles()
    private val originals = FakeRemote<PhotoDto>()
    private val thumbs = FakeRemote<PhotoDto>()
    private val reportPhotos = FakeRemote<PhotoDto>()
    private val pending = FakePendingStore()
    private val auth = FakeRemoteAuth()

    private fun TestScope.signIn(user: UserModel) {
        auth.uid = user.id
        val sync = PhotoUploadSync(items.table, reports.table, FakeCodec(), files, auth, originals, thumbs, reportPhotos, pending)
        backgroundScope.launch { sync.syncWhileSignedIn(user) }
        runCurrent()
    }

    private fun item(id: String, vararg photos: String) =
        foundItem(id = id).toEntity().copy(registeredBy = encargada.id, photoUrls = photos.toList())

    @Test
    fun photoReferencesAreParsed() {
        val ref = PhotoRef.of(PhotoRef.FOUND_ITEM_PHOTOS, "fi-1-0")
        assertEquals("fsphoto://found_item_photos/fi-1-0", ref)
        assertEquals(PhotoRef.FOUND_ITEM_PHOTOS to "fi-1-0", PhotoRef.parse(ref))
        assertNull(PhotoRef.parse("file:///data/a.jpg"))
        assertNull(PhotoRef.parse("fsphoto://sin-id/"))
        assertTrue(PhotoRef.isLocal("content://media/1"))
    }

    @Test
    fun aPhotoSurvivesTheBase64RoundTrip() {
        val bytes = byteArrayOf(-1, -40, 0, 42, 127)
        assertContentEquals(bytes, PhotoDto(bytes.toPhotoData()).bytes())
        assertNull(PhotoDto("no es base64 !!").bytes())
    }

    @Test
    fun staffUploadsOriginalsAndAThumbnailAndTheRowKeepsOnlyReferences() = runTest {
        items.upsert(listOf(item("fi-1", "file:///a.jpg", "file:///b.jpg")))
        signIn(encargada)
        assertEquals(
            listOf(PhotoRef.of(PhotoRef.FOUND_ITEM_PHOTOS, "fi-1-0"), PhotoRef.of(PhotoRef.FOUND_ITEM_PHOTOS, "fi-1-1")),
            items.byId("fi-1")?.photoUrls
        )
        assertEquals(listOf("fi-1-0", "fi-1-1"), originals.pushes)
        assertEquals(listOf("fi-1"), thumbs.pushes)
        assertEquals("file:///a.jpg@320", thumbs.docs.value.getValue("fi-1").bytes()?.decodeToString())
        // La foto queda en la caché: este teléfono la ve sin bajarla.
        assertTrue(files.exists(PhotoRef.cacheKey(PhotoRef.FOUND_ITEM_PHOTOS, "fi-1-1")))
        assertTrue(pending.writes.isEmpty())
    }

    @Test
    fun anUnreadablePhotoStaysLocalAndIsNotRetriedInALoop() = runTest {
        items.upsert(listOf(item("fi-1", "file:///rota.jpg")))
        signIn(encargada)
        items.upsert(listOf(item("fi-1", "file:///rota.jpg").copy(custodyDetail = "Locker 2")))
        runCurrent()
        assertEquals(listOf("file:///rota.jpg"), items.byId("fi-1")?.photoUrls)
        assertTrue(originals.pushes.isEmpty())
    }

    @Test
    fun withoutConnectionThePhotoWaitsInThePendingQueue() = runTest {
        originals.offline = true
        items.upsert(listOf(item("fi-1", "file:///a.jpg")))
        signIn(encargada)
        assertTrue((PhotoRef.FOUND_ITEM_PHOTOS to "fi-1-0") in pending.writes)
        assertTrue(PhotoRef.isRemote(items.byId("fi-1")!!.photoUrls.single()))
    }

    @Test
    fun aStudentUploadsOnlyTheirReportPhotoAndNeverItemPhotos() = runTest {
        items.upsert(listOf(item("fi-1", "file:///a.jpg")))
        reports.upsert(
            listOf(
                lostReport(id = "lr-1").toEntity().copy(ownerId = alumno.id, photoUrl = "file:///mia.jpg"),
                lostReport(id = "lr-2").toEntity().copy(ownerId = "uid-otro", photoUrl = "file:///ajena.jpg")
            )
        )
        signIn(alumno)
        assertEquals(PhotoRef.of(PhotoRef.REPORT_PHOTOS, "lr-1"), reports.byId("lr-1")?.photoUrl)
        assertEquals(alumno.id, reportPhotos.docs.value.getValue("lr-1").ownerId)
        assertEquals("file:///ajena.jpg", reports.byId("lr-2")?.photoUrl)
        assertTrue(originals.pushes.isEmpty())
    }

    @Test
    fun thePublicCopyPointsToTheThumbnailOnlyWhenPhotosWereUploaded() {
        val local = item("fi-1", "file:///a.jpg")
        assertNull(local.toPublicDto().thumbnail)
        val uploaded = item("fi-1", PhotoRef.of(PhotoRef.FOUND_ITEM_PHOTOS, "fi-1-0"))
        val public = uploaded.toPublicDto()
        assertEquals(PhotoRef.of(PhotoRef.FOUND_ITEM_THUMBS, "fi-1"), public.thumbnail)
        assertEquals(listOf(PhotoRef.of(PhotoRef.FOUND_ITEM_THUMBS, "fi-1")), public.toEntity("fi-1")?.photoUrls)
    }

    @Test
    fun theLoaderDownloadsOnceAndThenReadsTheCache() = runTest {
        val remote = object : bo.edu.ucb.encuentra.core.data.sync.RemoteCollection<PhotoDto> by thumbs {
            var fetches = 0
            override suspend fun fetch(id: String): PhotoDto? {
                fetches++
                return PhotoDto("hola".encodeToByteArray().toPhotoData())
            }
        }
        val loader = RemotePhotoLoader(files, mapOf(PhotoRef.FOUND_ITEM_THUMBS to remote))
        val ref = PhotoRef.of(PhotoRef.FOUND_ITEM_THUMBS, "fi-9")
        assertEquals("/cache/found_item_thumbs_fi-9.jpg", loader.localPath(ref))
        assertEquals("/cache/found_item_thumbs_fi-9.jpg", loader.localPath(ref))
        assertEquals(1, remote.fetches)
        assertNull(loader.localPath("fsphoto://otra_coleccion/x"))
    }
}
