import { Link } from 'react-router-dom';
import api from '../../api/reviewApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useAuth from '../../hooks/useAuth.js';
import useResource from '../../hooks/useResource.js';
import StatePanel from '../../components/StatePanel.jsx';
import { displayDate } from '../../utils/display.js';

const load = (signal) => api.reviewQueue({ signal });

function Queue() {
  const result = useResource(load);
  if (result.status === 'loading') return <StatePanel title="Loading review queue" message="Getting items..." loading />;
  if (result.status === 'error') return <StatePanel title="Review queue unavailable" message={getResourceError(result.error).message} error onRetry={result.retry} />;
  if (result.data.length === 0) return <StatePanel title="Nothing to review" message="No items are waiting for manual review." />;
  return <div className="table-responsive surface p-3"><table className="table align-middle mb-0">
    <thead><tr><th>Application</th><th>Source</th><th>Reason</th><th>Since</th><th /></tr></thead>
    <tbody>{result.data.map((item, index) => {
      const tab = item.source === 'COMPLIANCE' ? 'compliance' : 'verification';
      const doc = item.documentId ? `&doc=${item.documentId}` : '';
      return <tr key={`${item.source}-${item.applicationId}-${index}`}>
        <td>#{item.applicationId}</td><td>{item.source}</td><td>{item.reason}</td><td>{displayDate(item.since)}</td>
        <td><Link className="btn btn-sm btn-outline-primary" to={`/applications/${item.applicationId}?tab=${tab}${doc}`}>Review</Link></td>
      </tr>;
    })}</tbody>
  </table></div>;
}

export default function Verification() {
  const { user } = useAuth();
  return <section aria-labelledby="page-title">
    <p className="eyebrow">Verification</p><h1 id="page-title" className="mb-3">Manual review queue</h1>
    {['ADMIN', 'OFFICER'].includes(user.role) ? <Queue />
      : <StatePanel title="Reviewer access required" message="The review queue is available to Officer and Admin accounts." />}
  </section>;
}
