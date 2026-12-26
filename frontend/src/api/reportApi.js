import client from './axiosClient.js';
import { recordId } from './resourceData.js';
export async function fetchReport(id, { signal } = {}, api = client) {
  const response = await api.get(`/reports/${recordId(id)}`, { responseType: 'blob', timeout: 120000, signal, headers: { Accept: 'application/pdf' } });
  if (!response.headers['content-type']?.toLowerCase().startsWith('application/pdf') || !response.data?.size) throw new Error('Server did not return a PDF report.');
  return response.data;
}
