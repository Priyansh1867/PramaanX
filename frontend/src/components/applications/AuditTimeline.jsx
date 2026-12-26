import { auditTimestamp } from '../../utils/auditTimestamp.js';
import useWorkspaceParams from '../../hooks/useWorkspaceParams.js';
import { ACTIVITY_EVENT } from '../../utils/activityEvents.js';
import { useCallback, useEffect } from 'react';
import api from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';

export default function AuditTimeline({ applicationId, refreshKey = 0 }) {
  const [params, setParams] = useWorkspaceParams();
  const rawPage = params.get('auditPage') || '0';
  const page = /^\d+$/.test(rawPage) && Number.isSafeInteger(Number(rawPage)) ? Number(rawPage) : 0;
  function setPage(nextPage) {
    setParams((current) => { const next = new URLSearchParams(current); if (nextPage) next.set('auditPage', String(nextPage)); else next.delete('auditPage'); return next; });
  }
  const load = useCallback((signal) => {
    void refreshKey;
    return api.audit(applicationId, page, { signal });
  }, [applicationId, page, refreshKey]);
  const history = useResource(load);
  useEffect(() => { window.addEventListener(ACTIVITY_EVENT, history.retry); return () => window.removeEventListener(ACTIVITY_EVENT, history.retry); }, [history.retry]);
  return <section aria-labelledby="audit-title">
    <div className="d-flex justify-content-between gap-3 align-items-center mb-3"><h2 id="audit-title" className="h4 mb-0">Audit timeline</h2><button type="button" className="btn btn-sm btn-outline-secondary" onClick={history.retry}>Refresh history</button></div>
    {history.status === 'loading' ? <StatePanel title="Loading history" message="Getting the latest recorded activity..." loading />
      : history.status === 'error' ? <StatePanel title="History unavailable" message={getResourceError(history.error).message} error onRetry={history.retry} />
        : history.data.content.length === 0 ? <StatePanel title="No audit events yet" message="Recorded application activity will appear here. Earlier operations are not backfilled." />
          : <><ol className="audit-timeline surface p-4">{history.data.content.map((entry) => <li key={entry.id}>
            <div className="d-flex flex-wrap justify-content-between gap-2"><strong>{entry.action.replaceAll('_', ' ').toLowerCase()}</strong><time dateTime={auditTimestamp(entry.createdAt).iso} title={auditTimestamp(entry.createdAt).title} className="small text-secondary">{auditTimestamp(entry.createdAt).label}</time></div>
            <p className="mb-1 mt-2">{entry.summary}</p><span className="small text-secondary">By {entry.actorName}</span>
          </li>)}</ol></>}
    {history.status === 'ready' && (page > 0 || history.data.hasNext) && <nav aria-label="Audit history pages" className="d-flex justify-content-between align-items-center mt-3"><button className="btn btn-outline-secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Newer events</button><span className="small">Page {page + 1}</span><button className="btn btn-outline-secondary" disabled={!history.data.hasNext} onClick={() => setPage(page + 1)}>Older events</button></nav>}
  </section>;
}
