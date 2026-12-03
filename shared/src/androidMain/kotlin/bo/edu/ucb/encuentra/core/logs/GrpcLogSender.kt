package bo.edu.ucb.encuentra.core.logs

import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity
import bo.edu.ucb.encuentra.core.logs.proto.GrpcLogServiceClient
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import com.squareup.wire.GrpcClient
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.util.concurrent.TimeUnit

/**
 * G01 · Cliente gRPC de LogService (Wire + OkHttp). Con `http://` usa HTTP/2 sin TLS (h2c), como el servidor de la
 * clase en el emulador (`http://10.0.2.2:50051`); con `https://` negocia HTTP/2 normal.
 */
class GrpcLogSender(private val baseUrl: String) : LogSender {

    private val client by lazy {
        val okHttp = OkHttpClient.Builder()
            .protocols(
                if (baseUrl.startsWith("http://")) listOf(Protocol.H2_PRIOR_KNOWLEDGE)
                else listOf(Protocol.HTTP_2, Protocol.HTTP_1_1)
            )
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
        GrpcLogServiceClient(GrpcClient.Builder().client(okHttp).baseUrl(baseUrl).build())
    }

    override suspend fun send(logs: List<AppLogEntity>): Boolean {
        val ack = client.SendLogs().execute(logs.toBatch(AppEnvironment.current, "android"))
        return ack.received >= 0
    }

    private companion object {
        const val TIMEOUT_SECONDS = 20L
    }
}
