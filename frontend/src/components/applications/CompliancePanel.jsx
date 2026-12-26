import { useCallback, useState } from 'react';
import useAuth from '../../hooks/useAuth.js';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';
import { normalizeCompliance, reviewStatus } from '../../utils/reviewStatus.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../StatePanel.jsx';

export default function CompliancePanel({ applicationId, onEvaluated }) {
  const { user } = useAuth();
  const [running, setRunning] = useState(false);
  const [runError, setRunError] = useState('');
  const load = useCallback(async (signal) => normalizeCompliance(await api.compliance(applicationId, { signal })), [applicationId]);
  const result = useResource(load);
  const missing = [404, 405, 501].includes(result.error?.response?.status);
  async function run() {
    setRunning(true); setRunError('');
    try { await api.runCompliance(applicationId); result.retry(); onEvaluated?.(); }
    catch (error) { setRunError(getResourceError(error).message); }
    finally { setRunning(false); }
  }
  return <section aria-labelledby="compliance-title"><h2 className="h4" id="compliance-title">Compliance checklist</h2>
    <p className="text-secondary">Recorded rule outcomes support the final review decision.</p>
    {['ADMIN', 'OFFICER'].includes(user.role) && <button type="button" className="btn btn-primary mb-3" disabled={running} onClick={run}>{running ? 'Checking...' : 'Run compliance check'}</button>}
    {runError && <div role="alert" className="alert alert-danger">{runError}</div>}
    {result.status === 'loading' ? <StatePanel title="Loading compliance results" message="Getting recorded rule outcomes..." loading />
      : result.status === 'error' ? <StatePanel title={missing ? 'Compliance integration pending' : 'Compliance results unavailable'} message={missing ? 'The checklist service is not available yet. No compliance decision has been inferred.' : getResourceError(result.error).message} error onRetry={result.retry} />
        : result.data.length === 0 ? <StatePanel title="No evaluations recorded" message="An empty checklist does not establish compliance. Run the review workflow when evaluation becomes available." />
          : <><div className="d-flex flex-wrap gap-3 small mb-3"><span>{result.data.filter((row) => row.status === 'COMPLIANT').length} compliant</span><span>{result.data.filter((row) => row.status === 'NON_COMPLIANT').length} non-compliant</span><span>{result.data.filter((row) => row.status === 'MANUAL_REVIEW_REQUIRED').length} manual review</span></div>
            <ul className="list-group">{result.data.map((row, index) => { const status = reviewStatus(row.status); return <li key={row.id ?? `${row.ruleCode}-${index}`} className="list-group-item p-3"><div className="d-flex flex-wrap justify-content-between gap-3"><strong>{row.ruleCode}</strong><span className={`badge text-bg-${status.tone}`}>{status.label}</span></div><p className="mt-2 mb-1">{row.description}</p><p className="text-secondary small mb-0">{row.reason || 'No explanation recorded.'}</p></li>; })}</ul></>}
  </section>;
}
