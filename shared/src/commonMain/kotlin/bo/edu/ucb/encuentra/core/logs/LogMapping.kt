package bo.edu.ucb.encuentra.core.logs

import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity
import bo.edu.ucb.encuentra.core.logs.proto.ApiLog
import bo.edu.ucb.encuentra.core.logs.proto.LogBatch
import bo.edu.ucb.encuentra.core.util.AppEnvironment

/** G01 · Filas del buffer → mensaje protobuf (clases generadas por Wire desde log_service.proto). */
fun List<AppLogEntity>.toBatch(environment: AppEnvironment, platform: String): LogBatch = LogBatch(
    logs = map { log ->
        ApiLog(
            level = log.level,
            tag = log.tag,
            message = log.message,
            stacktrace = log.stacktrace,
            user_id = log.userId,
            version_code = environment.versionCode,
            version_name = environment.versionName,
            flavor = environment.flavor,
            platform = platform,
            timestamp = log.at
        )
    }
)
