import { useEffect, useRef, useState } from 'react';
import { fetchReport } from '../../api/reportApi.js';
import { announceActivityChange } from '../../utils/activityEvents.js';
export default function ExportReportButton({ applicationId }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const request = useRef(null);
  useEffect(() => () => request.current?.abort(), []);
  async function download() {
    if (request.current) return;
    const controller = new AbortController(); request.current = controller; setBusy(true); setError('');
    try {
      const blob = await fetchReport(applicationId, { signal: controller.signal });
      if (controller.signal.aborted) return;
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a'); link.href = url; link.download = `pramaanx-application-${applicationId}.pdf`;
      document.body.append(link); link.click(); link.remove(); setTimeout(() => URL.revokeObjectURL(url), 1000);
      announceActivityChange();
    } catch (failure) {
      if (!controller.signal.aborted) setError(failure.response?.status === 403 ? 'Reviewer access is required to export this report.' : 'Report export failed. Please try again.');
    } finally { if (!controller.signal.aborted) setBusy(false); request.current = null; }
  }
  return <div className="mb-3"><button type="button" className="btn btn-outline-primary" disabled={busy} onClick={download}>{busy ? 'Preparing PDF…' : 'Export PDF report'}</button>{error && <p role="alert" className="text-danger mt-2">{error}</p>}</div>;
}
