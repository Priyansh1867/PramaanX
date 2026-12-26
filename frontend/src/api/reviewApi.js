import client from './axiosClient.js';
import { recordId, unwrapList, unwrapResource } from './resourceData.js';

export function createReviewApi(api = client) {
  return {
    async extractions(applicationId, { signal } = {}) { return unwrapList(await api.get(`/applications/${recordId(applicationId)}/extractions`, { signal })); },
    async extract(documentId, { signal } = {}) { return unwrapResource(await api.post(`/documents/${recordId(documentId)}/extract`, undefined, { signal, timeout: 120000 })); },
    async updateExtractedData(documentId, payload, { signal } = {}) { return unwrapResource(await api.put(`/documents/${recordId(documentId)}/extracted-data`, payload, { signal })); },
    async download(documentId, { signal } = {}) { return (await api.get(`/documents/${recordId(documentId)}/download`, { responseType: 'blob', signal })).data; },
    async compliance(applicationId, { signal } = {}) {
      const report = unwrapResource(await api.get(`/compliance/${recordId(applicationId)}`, { signal }));
      if (!Array.isArray(report.items)) throw new Error('The server returned an unexpected list. Please try again.');
      return report.items;
    },
    async runCompliance(applicationId) { return unwrapResource(await api.post(`/compliance/${recordId(applicationId)}/run`, undefined, { timeout: 120000 })); },
    async verifyStored(applicationId, document, { signal } = {}) {
      const blob = (await api.get(`/documents/${recordId(document.id)}/download`, { responseType: 'blob', signal })).data;
      const form = new FormData();
      form.append('applicationId', recordId(applicationId));
      form.append('file', blob, document.originalFilename);
      return unwrapResource(await api.post(`/verification/${recordId(document.id)}/upload`, form, { signal, timeout: 120000 }));
    },
    async history(documentId, { signal } = {}) { return unwrapList(await api.get(`/verification/${recordId(documentId)}/history`, { signal })); },
  };
}

export default createReviewApi();
