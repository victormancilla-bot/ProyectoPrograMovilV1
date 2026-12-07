// Prueba rápida: envía un lote al servidor local como lo haría la app.
import grpc from '@grpc/grpc-js';
import { fileURLToPath } from 'node:url';
import protoLoader from '@grpc/proto-loader';
const PROTO = new URL('../../shared/src/commonMain/proto/ucb/logs/log_service.proto', import.meta.url);
const def = protoLoader.loadSync(fileURLToPath(PROTO), { keepCase: true });
const { LogService } = grpc.loadPackageDefinition(def).ucb.logs;
const client = new LogService('localhost:50051', grpc.credentials.createInsecure());
client.SendLogs({ logs: [{ level: 'ERROR', tag: 'selftest', message: 'hola desde la prueba', flavor: 'dev', platform: 'node', timestamp: Date.now() }] },
  (err, ack) => { console.log(err ? 'ERROR ' + err.message : 'ACK recibidos=' + ack.received); process.exit(err ? 1 : 0); });
