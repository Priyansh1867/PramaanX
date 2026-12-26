import ManualReviewBadge from '../../components/applications/ManualReviewBadge.jsx';
import ReviewerDecisionPanel from '../../components/applications/ReviewerDecisionPanel.jsx';
import ExportReportButton from '../../components/applications/ExportReportButton.jsx';
import VerificationHistoryPanel from '../../components/applications/VerificationHistoryPanel.jsx';
import useWorkspaceParams from '../../hooks/useWorkspaceParams.js';
import CompliancePanel from '../../components/applications/CompliancePanel.jsx';
import ExtractionReviewPanel from '../../components/applications/ExtractionReviewPanel.jsx';
import AnomalyList from './AnomalyList.jsx';
import useAuth from '../../hooks/useAuth.js';
import StatusBadge from '../../components/StatusBadge.jsx';
import DocumentUploadPanel from '../../components/applications/DocumentUploadPanel.jsx';
import AuditTimeline from '../../components/applications/AuditTimeline.jsx';
import { announceActivityChange } from '../../utils/activityEvents.js';
import ApplicationSections from '../../components/applications/ApplicationSections.jsx';
import { sectionFromParams } from '../../config/applicationSections.js';
import { useCallback, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import applicationApi from '../../api/applicationApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import { displayDate } from '../../utils/display.js';
import StatePanel from '../../components/StatePanel.jsx';

export default function ApplicationDetailPage() {
  const { applicationId } = useParams();
  const [params, setParams] = useWorkspaceParams();
  const tab = sectionFromParams(params);
  function setTab(name) {
    setParams((current) => { const next = new URLSearchParams(current); next.set('tab', name); return next; });
  }
  const [refreshKey, setRefreshKey] = useState(0);
  const { user } = useAuth();
  const location = useLocation();
  const load = useCallback((signal) => applicationApi.get(applicationId, { signal }), [applicationId]);
  const result = useResource(load);
  const listSearch = typeof location.state?.listSearch === 'string' && location.state.listSearch.startsWith('?') ? location.state.listSearch : '';
  const back = <Link to={`/applications${listSearch}`} className="small">&larr; Back to applications</Link>;
  if (result.status === 'loading') return <>{back}<div className="mt-4"><StatePanel title="Loading application" message="Getting the application details..." loading /></div></>;
  if (result.status === 'error') return <>{back}<div className="mt-4"><StatePanel title={result.error.response?.status === 404 ? 'Application not found' : 'Application could not be loaded'} message={getResourceError(result.error).message} error onRetry={result.retry} /></div></>;
  const application = result.data;

  return <section aria-labelledby="page-title">
    {back}<p className="eyebrow mt-4">APPLICATION #{application.id}</p>
    <div className="d-flex flex-wrap align-items-center gap-3 mb-3"><h1 id="page-title" className="mb-0">{application.title}</h1><StatusBadge status={application.status} />{['ADMIN', 'OFFICER'].includes(user.role) && <ManualReviewBadge key={`${application.id}-${refreshKey}`} applicationId={application.id} />}</div>
    {location.state?.created && <div className="alert alert-success" role="status">Application draft created.</div>}
    <div className="surface p-4 mb-4"><h2 className="h5 mb-3">Application overview</h2>
      <dl className="row application-metadata mb-0">
        <div className="col-md-6"><dt>Institution</dt><dd>{application.institutionName || `Institution #${application.institutionId ?? '-'}`}</dd></div>
        <div className="col-md-6"><dt>Academic year</dt><dd>{application.academicYear || 'Not available'}</dd></div>
        <div className="col-md-6"><dt>Created</dt><dd>{displayDate(application.createdAt)}</dd></div>
        <div className="col-md-6"><dt>Last updated</dt><dd>{displayDate(application.updatedAt)}</dd></div>
        <div className="col-12"><dt>Description</dt><dd className="application-description">{application.description || 'No description provided.'}</dd></div>
      </dl>
    </div>
    {['ADMIN', 'OFFICER'].includes(user.role) && <ExportReportButton key={application.id} applicationId={application.id} />}
    {['ADMIN', 'OFFICER'].includes(user.role) && <ReviewerDecisionPanel application={application} />}
    <ApplicationSections value={tab} onChange={setTab} />
    <div role="tabpanel" id={`panel-${tab}`} aria-labelledby={`tab-${tab}`} tabIndex={0}>
      {tab === 'documents' ? <DocumentUploadPanel key={application.id} applicationId={application.id} onUploaded={() => { setRefreshKey((value) => value + 1); announceActivityChange(); }} />
        : tab === 'anomalies' ? (['ADMIN', 'OFFICER'].includes(user.role) ? <><p className="small text-secondary">Automated findings support reviewer decisions. AI-derived findings, where present, are advisory.</p><AnomalyList key={application.id} id={application.id} onChanged={announceActivityChange} /></> : <StatePanel title="Reviewer access required" message="Anomaly review is available to Officer and Admin accounts." />)
        : tab === 'compliance' ? <CompliancePanel key={application.id} applicationId={application.id} onEvaluated={() => setRefreshKey((value) => value + 1)} />
        : tab === 'verification' ? <VerificationHistoryPanel key={application.id} applicationId={application.id} />
        : tab === 'extraction' ? <ExtractionReviewPanel key={application.id} applicationId={application.id} />
        : tab === 'audit' ? <AuditTimeline key={application.id} applicationId={application.id} refreshKey={refreshKey} />
          : <div className="surface p-4"><h2 className="h5">Application workspace</h2><p className="text-secondary mb-0">Use the tabs to upload documents, review saved extraction, inspect findings and source checks, and follow recorded activity. Compliance results depend on the checklist service being available.</p></div>}
    </div>
  </section>;
}
