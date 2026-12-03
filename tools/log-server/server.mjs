// G01 · LogService de prueba: imprime cada log que llega y lo guarda en logs.jsonl.
// Uso: npm install && npm start   (escucha en 0.0.0.0:50051; desde el emulador es http://10.0.2.2:50051)
import grpc from '@grpc/grpc-js';
import { fileURLToPath } from 'node:url';
import protoLoader from '@grpc/proto-loader';
import { appendFileSync } from 'node:fs';

const PROTO = new URL('../../shared/src/commonMain/proto/ucb/logs/log_service.proto', import.meta.url);
const def = protoLoader.loadSync(fileURLToPath(PROTO), { keepCase: true, longs: Number });
const { LogService } = grpc.loadPackageDefinition(def).ucb.logs;

const server = new grpc.Server();
server.addService(LogService.service, {
  SendLogs(call, callback) {
    const logs = call.request.logs ?? [];
    for (const log of logs) {
      const when = new Date(log.timestamp).toLocaleString();
      console.log(`[${when}] ${log.level} ${log.flavor}/${log.platform} v${log.version_name || '-'} user=${log.user_id || '-'} ${log.tag}: ${log.message}`);
      appendFileSync('logs.jsonl', JSON.stringify(log) + '\n');
    }
    callback(null, { received: logs.length });
  }
});

const port = process.env.PORT ?? '50051';
server.bindAsync(`0.0.0.0:${port}`, grpc.ServerCredentials.createInsecure(), () => {
  console.log(`LogService escuchando en 0.0.0.0:${port}`);
});
