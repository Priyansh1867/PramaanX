import { useCallback } from 'react';
import api from '../../api/reviewApi.js';
import useResource from '../../hooks/useResource.js';

export default function ManualReviewBadge({ applicationId }) {
  const load = useCallback((signal) => api.summary(applicationId, { signal }), [applicationId]);
  const result = useResource(load);
  if (result.status !== 'ready' || !(result.data.manualReview > 0)) return null;
  return <span className="badge text-bg-warning">Manual Review Required</span>;
}
