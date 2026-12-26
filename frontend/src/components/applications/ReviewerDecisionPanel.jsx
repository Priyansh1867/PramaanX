export default function ReviewerDecisionPanel({ application }) {
  return <section className="surface p-4 mb-4" aria-labelledby="review-decision-title">
    <h2 id="review-decision-title" className="h5">Reviewer decision</h2>
    <p>Recorded status: <strong>{application.status}</strong></p>
    <p className="application-description">{application.reviewComment || 'No reviewer comment recorded.'}</p>
    <p className="small text-secondary" role="status">Decision submission is awaiting the application workflow API (M1). Approval and rejection are currently unavailable.</p>
    <button className="btn btn-success me-2" type="button" disabled>Approve</button>
    <button className="btn btn-outline-danger" type="button" disabled>Reject</button>
  </section>;
}
