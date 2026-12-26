import { Link } from 'react-router-dom';
import DocumentDownload from './DocumentDownload.jsx';
import { useCallback, useEffect, useRef, useState } from 'react';
import api from '../../api/activityApi.js';
import { getResourceError } from '../../api/resourceData.js';
import useResource from '../../hooks/useResource.js';
import { validateUpload } from '../../utils/uploadValidation.js';
import StatePanel from '../StatePanel.jsx';

const loadTypes = (signal) => api.types({ signal });

export default function DocumentUploadPanel({ applicationId, onUploaded }) {
  const types = useResource(loadTypes);
  const loadDocs = useCallback((signal) => api.documents(applicationId, { signal }), [applicationId]);
  const documents = useResource(loadDocs);
  const fileInput = useRef(null);
  const controller = useRef(null);
  const [progress, setProgress] = useState(null);
  useEffect(() => () => controller.current?.abort(), []);
  const [file, setFile] = useState(null);
  const [code, setCode] = useState('');
  const [errors, setErrors] = useState({});
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [success, setSuccess] = useState('');

  async function submit(event) {
    event.preventDefault();
    if (pending) return;
    const next = validateUpload(file, code, types.data || []);
    setErrors(next); setMessage(''); setSuccess('');
    if (Object.keys(next).length) {
      event.currentTarget.elements.namedItem(Object.keys(next)[0])?.focus();
      return;
    }
    setPending(true); setProgress(null);
    controller.current = new AbortController();
    try {
      await api.upload(applicationId, file, code, { signal: controller.current.signal, onUploadProgress: (event) => {
        if (event.total > 0) setProgress(Math.min(100, Math.max(0, Math.round(event.loaded / event.total * 100))));
      } });
      setFile(null); if (fileInput.current) fileInput.current.value = '';
      setSuccess('Document uploaded. The document list and activity history have been refreshed.');
      documents.retry(); onUploaded();
    } catch (error) {
      if (controller.current.signal.aborted) return;
      const failure = getResourceError(error, ['file', 'documentTypeCode']);
      setMessage(error.response?.status === 413 ? 'The uploaded file exceeds the server size limit.' : failure.message);
      setErrors(failure.fields);
    } finally { setPending(false); }
  }

  return <section aria-labelledby="documents-title">
    <h2 id="documents-title" className="h4 mb-3">Documents</h2>
    {types.status === 'loading' ? <StatePanel title="Loading document types" message="Getting available upload types..." loading />
      : types.status === 'error' ? <StatePanel title="Document types unavailable" message={getResourceError(types.error).message} error onRetry={types.retry} />
        : types.data.length === 0 ? <StatePanel title="No active document types" message="An administrator needs to configure document types before uploading." />
          : <form noValidate onSubmit={submit} aria-busy={pending} className="surface p-4 mb-4">
            {success && <div className="alert alert-success" role="status">{success}</div>}
            {message && <div className="alert alert-danger" role="alert">{message}</div>}
            <div className="mb-3"><label htmlFor="documentTypeCode" className="form-label">Document type</label><select id="documentTypeCode" name="documentTypeCode" className={`form-select${errors.documentTypeCode ? ' is-invalid' : ''}`} value={code} disabled={pending} onChange={(event) => { setCode(event.target.value); setErrors({}); }} aria-invalid={errors.documentTypeCode ? 'true' : undefined} aria-describedby={errors.documentTypeCode ? 'documentTypeCode-error' : undefined}><option value="">Choose a document type</option>{types.data.map((type) => <option key={type.code} value={type.code}>{type.name}</option>)}</select>{errors.documentTypeCode && <div id="documentTypeCode-error" className="invalid-feedback">{errors.documentTypeCode}</div>}</div>
            <div className="mb-3"><label htmlFor="file" className="form-label">Document file</label><input ref={fileInput} id="file" name="file" type="file" accept=".pdf,.jpg,.jpeg,.png" className={`form-control${errors.file ? ' is-invalid' : ''}`} disabled={pending} onChange={(event) => { setFile(event.target.files[0] || null); setErrors({}); setMessage(''); setSuccess(''); }} aria-invalid={errors.file ? 'true' : undefined} aria-describedby={errors.file ? 'file-error' : 'file-hint'} />{errors.file ? <div id="file-error" className="invalid-feedback">{errors.file}</div> : <div id="file-hint" className="form-text">PDF, JPG or PNG. Maximum 10 MB; document-type limits may be smaller. Uploading the same type creates a new version.</div>}</div>
            {pending && <div className="mb-3" role="status"><label htmlFor="upload-progress" className="small d-block">{progress === 100 ? 'File sent. Waiting for the server to save it...' : progress == null ? 'Sending document...' : `Sending document: ${progress}%`}</label><progress id="upload-progress" className="w-100" max={100} value={progress ?? undefined} /></div>}
            <button className="btn btn-primary" type="submit" disabled={pending}>{pending ? 'Uploading...' : 'Upload document'}</button>
          </form>}
    <div className="mt-3">{documents.status === 'loading' ? <p role="status">Loading documents...</p>
      : documents.status === 'error' ? <StatePanel title="Documents could not be loaded" message={getResourceError(documents.error).message} error onRetry={documents.retry} />
        : documents.data.length === 0 ? <p className="text-secondary">No documents uploaded yet.</p>
          : <ul className="list-group">{documents.data.map((doc) => <li key={doc.id} className="list-group-item d-flex flex-wrap justify-content-between gap-2"><div><strong className="document-filename">{doc.originalFilename}</strong><span className="d-block small text-secondary">{doc.documentTypeCode} / Version {doc.currentVersion}</span></div><div className="d-flex flex-wrap align-items-center gap-3"><span className="small">{doc.status}</span><Link className="btn btn-sm btn-outline-secondary" to={`/applications/${applicationId}?tab=verification&doc=${doc.id}`}>Verification history</Link><DocumentDownload document={doc} /></div></li>)}</ul>}</div>
  </section>;
}
