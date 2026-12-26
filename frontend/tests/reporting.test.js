import test from 'node:test';
import assert from 'node:assert/strict';
import { auditTimestamp } from '../src/utils/auditTimestamp.js';
import { fetchReport } from '../src/api/reportApi.js';
test('audit timestamp handles missing values and exposes unambiguous UTC', () => {
  for (const value of [null, '', 'invalid', undefined]) assert.equal(auditTimestamp(value).label, 'Time unavailable');
  const result = auditTimestamp('2026-01-01T23:30:00Z', 'Asia/Kolkata');
  assert.match(result.label, /2 Jan 2026/); assert.equal(result.iso, '2026-01-01T23:30:00.000Z');
});
test('report API requests binary PDF and rejects error payloads', async () => {
  const blob = new Blob(['%PDF-test'], { type: 'application/pdf' });
  const api = { get: async (url, config) => { assert.equal(url, '/reports/7'); assert.equal(config.responseType, 'blob'); return { data: blob, headers: { 'content-type': 'application/pdf' } }; } };
  assert.equal(await fetchReport(7, {}, api), blob);
  await assert.rejects(fetchReport(7, {}, { get: async () => ({ data: new Blob(['error']), headers: { 'content-type': 'application/json' } }) }));
});
