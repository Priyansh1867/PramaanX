import { useCallback, useEffect, useRef, useState } from 'react';
import useWorkspaceParams from '../../hooks/useWorkspaceParams.js';
import api from '../../api/reviewApi.js';
import activity from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { selectedDocument } from '../../config/applicationSections.js';
import { reviewStatus } from '../../utils/reviewStatus.js';
import { announceActivityChange } from '../../utils/activityEvents.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';
import DocumentPicker from './DocumentPicker.jsx';

function History({ document }) {
  const load = useCallback((signal) => api.history(document.id, { signal }), [document.id]);
  const history = useResource(load);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const controller = useRef(null);
  useEffect(() => () => controller.current?.abort(), []);
  async function verify() {
    if (pending) return;
    setPending(true); setMessage(''); controller.current = new AbortController();
    try { await api.verifyStored(document, { signal: controller.current.signal }); history.retry(); announceActivityChange(); }
    catch (error) { if (!controller.current.signal.aborted) setMessage(getResourceError(error).message); }
    finally { setPending(false); }
  }
  return <>
    <div className="d-flex flex-wrap gap-2 mb-3"><button className="btn btn-primary" disabled={pending} onClick={verify}>{pending ? 'Verifying...' : 'Verify stored file'}</button><button className="btn btn-outline-secondary" disabled={pending} onClick={history.retry}>Refresh verification</button></div>
    {message && <div role="alert" className="alert alert-danger">{message}</div>}
    {pending && <p role="status">Checking the saved document. The recorded result may require manual review.</p>}
    {history.status === 'loading' ? <StatePanel title="Loading verification history" message="Getting recorded source checks..." loading />
      : history.status === 'error' ? <StatePanel title="Verification history unavailable" message={getResourceError(history.error).message} error onRetry={history.retry} />
        : history.data.length === 0 ? <StatePanel title="No verification checks recorded" message="The document has not been verified by this workflow." />
          : <ul className="list-group">{history.data.map((entry) => { const state = reviewStatus(entry.status, 'verification', entry.verified, entry.needsHumanReview); return <li key={entry.id} className="list-group-item p-3"><div className="d-flex flex-wrap justify-content-between gap-2"><strong>{entry.method?.replaceAll('_', ' ') || 'Source check'}</strong><span className={`badge text-bg-${state.tone}`}>{state.label}</span></div><p className="my-2">{entry.responseSummary || 'No summary recorded.'}</p><p className="small text-secondary mb-0">{entry.sourceName || 'No registered source recorded'}</p></li>; })}</ul>}
  </>;
}

export default function VerificationHistoryPanel({ applicationId }) {
  const [params, setParams] = useWorkspaceParams();
  const load = useCallback((signal) => activity.documents(applicationId, { signal }), [applicationId]);
  const documents = useResource(load);
  const document = selectedDocument(documents.data || [], params.get('doc'));
  return <section aria-labelledby="verification-title"><h2 className="h4" id="verification-title">Verification history</h2><p className="text-secondary">Review actual source-check outcomes. Unavailable sources and unsupported signatures require human review.</p>
    {documents.status === 'loading' ? <StatePanel title="Loading documents" message="Getting available documents..." loading />
      : documents.status === 'error' ? <StatePanel title="Documents unavailable" message={getResourceError(documents.error).message} error onRetry={documents.retry} />
        : !document ? <StatePanel title="Upload a document first" message="Verification checks are linked to saved documents." />
          : <><DocumentPicker documents={documents.data} value={document.id} onChange={(id) => setParams((current) => { const next = new URLSearchParams(current); next.set('doc', id); return next; }, { replace: true })} /><History key={document.id} document={document} /></>}
  </section>;
}
