package bo.edu.ucb.encuentra.core.data.push

import bo.edu.ucb.encuentra.core.data.sync.RemoteCollection
import bo.edu.ucb.encuentra.core.data.sync.canSync
import bo.edu.ucb.encuentra.core.domain.model.AppNotification
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging
import bo.edu.ucb.encuentra.core.domain.repository.PushTokenRegistry
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

/** `push_tokens/{token}`: de quién es el token de este teléfono (lo usaría un servidor para mandar push directo). */
@Serializable
data class PushTokenDto(
    val userId: String = "",
    val platform: String = "",
    val updatedAt: Long = 0
)

/** N02 · Tópicos: todos los estudiantes, o el staff de su sede (y todo el staff). */
object PushTopics {
    const val ESTUDIANTE = "estudiante"
    const val STAFF = "staff"

    fun staffOf(campus: String) = "staff-${campus.lowercase()}"

    fun forUser(user: UserModel): Set<String> =
        if (user.role == Role.ESTUDIANTE) setOf(ESTUDIANTE) else setOf(STAFF, staffOf(user.campus.name))

    /** Todos los tópicos posibles: al cambiar de cuenta o de rol se sale de los que ya no corresponden. */
    fun all(campuses: List<String>): Set<String> = setOf(ESTUDIANTE, STAFF) + campuses.map(::staffOf)
}

/**
 * N02 · Guarda el token por usuario y lo suscribe a sus tópicos; al cerrar sesión se sale de los tópicos y borra el
 * token (el teléfono deja de recibir avisos de esa persona). Solo con cuenta de Google (las de prueba no usan Firebase).
 */
class FcmPushTokenRegistry(
    private val messaging: PushMessaging,
    private val tokens: RemoteCollection<PushTokenDto>,
    private val remoteAuth: RemoteAuth,
    private val allCampuses: List<String>,
    private val platform: String,
    private val clock: Clock
) : PushTokenRegistry {

    private var registeredToken: String? = null

    suspend fun register(user: UserModel) {
        if (!remoteAuth.canSync(user)) return
        val token = messaging.token() ?: return
        registeredToken = token
        safeCall { tokens.push(token, PushTokenDto(user.id, platform, clock.now().toEpochMilliseconds())) }
            .onFailure { println("UcbPush: no se pudo guardar el token: ${it.message}") }
        val mine = PushTopics.forUser(user)
        (PushTopics.all(allCampuses) - mine).forEach { safeCall { messaging.unsubscribe(it) } }
        mine.forEach { safeCall { messaging.subscribe(it) } }
    }

    override suspend fun unregister() {
        PushTopics.all(allCampuses).forEach { safeCall { messaging.unsubscribe(it) } }
        registeredToken?.let { token -> safeCall { tokens.delete(token) } }
        registeredToken = null
        safeCall { messaging.deleteToken() }
    }
}

/** Registra el token al iniciar sesión (corre junto a la sincronización de L06). */
class PushRegistrationSync(private val registry: FcmPushTokenRegistry) : RemoteSync {
    override suspend fun syncWhileSignedIn(user: UserModel?) {
        if (user != null) registry.register(user)
    }
}

/**
 * N02 · Convierte un mensaje push (consola de Firebase o servidor) en un aviso de la app. Datos opcionales:
 * `link` (deep link, por ejemplo `ucbencuentra://match/m-1`) y `type` (NEW_MATCH, CLAIM_UPDATE, RETENTION).
 */
object PushMessageMapper {
    fun toNotification(
        userId: String,
        messageId: String?,
        title: String?,
        body: String?,
        data: Map<String, String>,
        now: Instant
    ): AppNotification? {
        val text = body ?: data["body"]
        val heading = title ?: data["title"]
        if (heading.isNullOrBlank() && text.isNullOrBlank()) return null
        return AppNotification(
            id = ItemId("n-push-${messageId ?: now.toEpochMilliseconds().toString()}"),
            userId = userId,
            type = data["type"]?.let { t -> NotificationType.entries.firstOrNull { it.name == t } } ?: NotificationType.GENERAL,
            title = heading ?: "UCB Encuentra",
            body = text.orEmpty(),
            deepLink = data["link"]?.takeIf { it.startsWith("ucbencuentra://") },
            read = false,
            createdAt = now
        )
    }
}
