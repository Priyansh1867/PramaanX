import test from 'node:test';
import assert from 'node:assert/strict';
import { applicationSections, sectionFromParams, selectedDocument } from '../src/config/applicationSections.js';
import { createReviewApi } from '../src/api/reviewApi.js';
import { normalizeSummary } from '../src/utils/dashboardData.js';
import { reviewStatus, normalizeCompliance } from '../src/utils/reviewStatus.js';

const wrap = (data) => ({ data: { success: true, data } });
const summary = { applications: 2, documents: 1, unreadNotifications: 0, applicationStatusCounts: { DRAFT: 1, UNDER_REVIEW: 1 }, documentStatusCounts: { UPLOADED: 1 } };

test('application sections are complete, shareable and do not select unauthorized document IDs', () => {
  assert.deepEqual(applicationSections.map((item) => item.id), ['overview','documents','extraction','anomalies','compliance','verification','audit']);
  assert.equal(sectionFromParams(new URLSearchParams('tab=extraction&doc=7')), 'extraction');
  assert.equal(sectionFromParams(new URLSearchParams('tab=__proto__')), 'overview');
  assert.equal(selectedDocument([{id:7},{id:8}], '999').id, 7);
  assert.equal(selectedDocument([], '7'), null);
  assert.equal(selectedDocument([{id:7},{id:8}], '8').id, 8);
});

test('summary validation rejects inconsistent, negative, non-integer and incomplete metrics', () => {
  assert.deepEqual(normalizeSummary(summary), summary);
  for (const change of [{ applications: 3 }, { documents: -1 }, { unreadNotifications: '0' }, { applicationStatusCounts: [] }, { documentStatusCounts: { UPLOADED: 1.5 } }]) {
    assert.throws(() => normalizeSummary({ ...summary, ...change }));
  }
  assert.equal(normalizeSummary({ ...summary, applicationStatusCounts: { FUTURE_STATUS: 2 } }).applicationStatusCounts.FUTURE_STATUS, 2);
});

test('unknown/manual/unavailable review states never become successful verification', () => {
  assert.equal(reviewStatus('VERIFIED','verification',true,false).tone, 'success');
  assert.equal(reviewStatus('VERIFIED','verification',false,false).tone, 'warning');
  assert.equal(reviewStatus('VERIFIED','verification',true,true).tone, 'warning');
  for (const state of ['SOURCE_UNAVAILABLE','MANUAL_REVIEW_REQUIRED','UNKNOWN','__proto__']) {
    assert.notEqual(reviewStatus(state,'verification').tone, 'success');
  }
  assert.equal(reviewStatus('NOT_APPLICABLE').label, 'Not applicable');
});

test('compliance accepts explicit rule results and rejects malformed success data', () => {
  assert.equal(normalizeCompliance([{ id:1, rule:{ruleCode:'DOC-01',description:'Required document'},status:'PENDING' }])[0].ruleCode, 'DOC-01');
  assert.deepEqual(normalizeCompliance([]), []);
  assert.throws(() => normalizeCompliance([{}]));
  assert.throws(() => normalizeCompliance([{ruleCode:'DOC-01',status:'PENDING',reason:{bad:'shape'}}]));
});

test('review read endpoints preserve cancellation and extraction is never run by a read request', async () => {
  const controller = new AbortController();
  const seen = [];
  const api = createReviewApi({ get: async (url,config) => {
    assert.equal(config.signal,controller.signal); seen.push(url); return wrap(url.startsWith('/compliance') ? { items: [] } : []);
  } });
  await api.extractions(7,{signal:controller.signal});
  await api.history(8,{signal:controller.signal});
  await api.compliance(7,{signal:controller.signal});
  assert.deepEqual(seen,['/applications/7/extractions','/verification/8/history','/compliance/7']);
});

test('stored-file verification retrieves authorized bytes and never sends test QR or checkedBy overrides', async () => {
  const controller = new AbortController();
  const blob = new Blob(['saved-document'], {type:'application/pdf'});
  const api = createReviewApi({
    get: async (url,config) => { assert.equal(url,'/documents/8/download'); assert.equal(config.responseType,'blob'); assert.equal(config.signal,controller.signal); return {data:blob}; },
    post: async (url,body,config) => {
      assert.equal(url,'/verification/8/upload');
      assert.ok(body instanceof FormData);
      assert.deepEqual([...body.keys()],['applicationId','file']);
      assert.equal(body.get('applicationId'),'7');
      assert.equal(body.get('file').name,'noc.pdf');
      assert.equal(await body.get('file').text(),'saved-document');
      assert.equal(config.signal,controller.signal);
      return wrap({id:9,status:'MANUAL_REVIEW_REQUIRED'});
    },
  });
  assert.equal((await api.verifyStored(7,{id:8,originalFilename:'noc.pdf'},{signal:controller.signal})).status,'MANUAL_REVIEW_REQUIRED');
});

test('extraction action uses M2 POST contract without inventing field updates or identity fields', async () => {
  const api = createReviewApi({ post: async (url,body,config) => {
    assert.equal(url,'/documents/8/extract'); assert.equal(body,undefined); assert.equal(config.timeout,120000);
    return wrap({documentId:8,extractionStatus:'FAILED',readable:false});
  } });
  const result = await api.extract(8);
  assert.equal(result.extractionStatus,'FAILED');
});
