// S04 · Reglas de Firestore probadas con el emulador. Correr desde firebase/rules-test: `npm install` y `npm test`.
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc } from 'firebase/firestore';

let env;
const ESTUDIANTE = { uid: 'mateo', email: 'mateo@ucb.edu.bo' };
const OTRO = { uid: 'luis', email: 'luis@ucb.edu.bo' };
const STAFF = { uid: 'ana', email: 'ana@ucb.edu.bo' };
const AJENO = { uid: 'hacker', email: 'hacker@gmail.com' };

const db = (u) => env.authenticatedContext(u.uid, { email: u.email }).firestore();

const report = (owner, extra = {}) => ({
  ownerId: owner, title: 'Calculadora', category: 'ELECTRONICA', subcategory: 'CALCULADORA', description: 'Casio fx',
  campus: 'LA_PAZ', zone: 'BIBLIOTECA', lostFrom: 1, lostTo: 2, status: 'BUSCANDO', createdAt: 1, ...extra
});
const item = (by, extra = {}) => ({
  title: 'Calculadora', category: 'ELECTRONICA', subcategory: 'CALCULADORA', description: 'Casio con funda azul',
  campus: 'LA_PAZ', foundZone: 'BIBLIOTECA', foundAt: 1, custodyPlace: 'OFICINA', custodyDetail: '',
  status: 'DISPONIBLE', registeredBy: by, createdAt: 1, photoUrls: [], controlQuestions: ['¿Color?'], ...extra
});
const publicItem = { title: 'Calculadora', category: 'ELECTRONICA', subcategory: 'CALCULADORA', campus: 'LA_PAZ',
  foundZone: 'BIBLIOTECA', foundAt: 1, status: 'DISPONIBLE', controlQuestions: ['¿Color?'], retentionUntil: 9, createdAt: 1 };

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-ucb-encuentra',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') }
  });
});
after(() => env.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const f = ctx.firestore();
    await setDoc(doc(f, 'users/mateo'), { role: 'ESTUDIANTE' });
    await setDoc(doc(f, 'users/luis'), { role: 'ESTUDIANTE' });
    await setDoc(doc(f, 'users/ana'), { role: 'STAFF' });
    await setDoc(doc(f, 'lost_reports/lr-1'), report('mateo'));
    await setDoc(doc(f, 'found_items/fi-1'), item('ana'));
    await setDoc(doc(f, 'found_items_public/fi-1'), publicItem);
    await setDoc(doc(f, 'found_item_secrets/fi-1'), { expectedAnswers: ['Azul'] });
    await setDoc(doc(f, 'claims/cl-1'), { claimantId: 'mateo', foundItemId: 'fi-1', status: 'PENDIENTE', controlAnswers: [], number: 10001 });
  });
});

test('reporte de pérdida: solo el dueño y el staff lo leen', async () => {
  await assertSucceeds(getDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-1')));
  await assertSucceeds(getDoc(doc(db(STAFF), 'lost_reports/lr-1')));
  await assertFails(getDoc(doc(db(OTRO), 'lost_reports/lr-1')));
});

test('reporte de pérdida: se valida al escribir (campos y tamaños)', async () => {
  await assertSucceeds(setDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-2'), report('mateo')));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-3'), report('luis')));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-4'), report('mateo', { title: '' })));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-5'), report('mateo', { description: 'x'.repeat(1001) })));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'lost_reports/lr-6'), report('mateo', { lostFrom: 5, lostTo: 1 })));
  await assertFails(setDoc(doc(db(AJENO), 'lost_reports/lr-7'), report('hacker')));
});

test('objeto encontrado completo: solo staff; el estudiante ve la copia pública', async () => {
  await assertFails(getDoc(doc(db(ESTUDIANTE), 'found_items/fi-1')));
  await assertSucceeds(getDoc(doc(db(STAFF), 'found_items/fi-1')));
  await assertSucceeds(getDoc(doc(db(ESTUDIANTE), 'found_items_public/fi-1')));
  await assertFails(getDoc(doc(db(AJENO), 'found_items_public/fi-1')));
});

test('copia pública: no admite campos privados y solo la escribe el staff', async () => {
  await assertSucceeds(setDoc(doc(db(STAFF), 'found_items_public/fi-2'), publicItem));
  await assertFails(setDoc(doc(db(STAFF), 'found_items_public/fi-3'), { ...publicItem, description: 'Funda azul' }));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'found_items_public/fi-4'), publicItem));
});

test('objeto encontrado: el staff registra validado y a su nombre', async () => {
  await assertSucceeds(setDoc(doc(db(STAFF), 'found_items/fi-2'), item('ana')));
  await assertFails(setDoc(doc(db(STAFF), 'found_items/fi-3'), item('otra')));
  await assertFails(setDoc(doc(db(STAFF), 'found_items/fi-4'), item('ana', { controlQuestions: ['1', '2', '3', '4', '5', '6'] })));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'found_items/fi-5'), item('mateo')));
});

test('respuestas esperadas: nunca las ve un estudiante', async () => {
  await assertFails(getDoc(doc(db(ESTUDIANTE), 'found_item_secrets/fi-1')));
  await assertSucceeds(getDoc(doc(db(STAFF), 'found_item_secrets/fi-1')));
});

test('reclamos: el estudiante crea los suyos en PENDIENTE y no se aprueba solo', async () => {
  const nuevo = { claimantId: 'mateo', foundItemId: 'fi-1', status: 'PENDIENTE', controlAnswers: [], number: 10002 };
  await assertSucceeds(setDoc(doc(db(ESTUDIANTE), 'claims/cl-2'), nuevo));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'claims/cl-3'), { ...nuevo, status: 'APROBADO' }));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'claims/cl-4'), { ...nuevo, claimantId: 'luis' }));
  await assertSucceeds(updateDoc(doc(db(ESTUDIANTE), 'claims/cl-1'), { status: 'EN_VERIFICACION', controlAnswers: ['Azul'] }));
  await assertFails(updateDoc(doc(db(ESTUDIANTE), 'claims/cl-1'), { status: 'APROBADO' }));
  await assertSucceeds(updateDoc(doc(db(STAFF), 'claims/cl-1'), { status: 'APROBADO', reviewedBy: 'ana' }));
  await assertFails(getDoc(doc(db(OTRO), 'claims/cl-1')));
});

test('avisos (N03): solo los lee el destinatario, que solo los marca como leídos', async () => {
  const aviso = { userId: 'mateo', type: 'CLAIM_UPDATE', title: 'Reclamo aprobado', body: 'Pasa por la oficina', deepLink: null, read: false, createdAt: 1 };
  await assertSucceeds(setDoc(doc(db(STAFF), 'notifications/n-1'), aviso));
  await assertFails(setDoc(doc(db(STAFF), 'notifications/n-2'), { ...aviso, read: true }));
  await assertSucceeds(getDoc(doc(db(ESTUDIANTE), 'notifications/n-1')));
  await assertFails(getDoc(doc(db(OTRO), 'notifications/n-1')));
  await assertSucceeds(updateDoc(doc(db(ESTUDIANTE), 'notifications/n-1'), { read: true }));
  await assertFails(updateDoc(doc(db(ESTUDIANTE), 'notifications/n-1'), { body: 'otro texto' }));
});

test('auditoría: append-only y a nombre propio', async () => {

  const log = { action: 'CLAIM_CREATED', actorId: 'mateo', targetId: 'cl-1', detail: '#10001', at: Date.now() };
  await assertSucceeds(setDoc(doc(db(ESTUDIANTE), 'audit_logs/a-1'), log));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'audit_logs/a-2'), { ...log, actorId: 'luis' }));
  await assertFails(setDoc(doc(db(ESTUDIANTE), 'audit_logs/a-3'), { ...log, at: Date.now() + 3_600_000 }));
  await assertFails(updateDoc(doc(db(STAFF), 'audit_logs/a-1'), { detail: 'cambiado' }));
  await assertFails(getDoc(doc(db(ESTUDIANTE), 'audit_logs/a-1')));
});
