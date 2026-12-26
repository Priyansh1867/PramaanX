export function auditTimestamp(value, timeZone) {
  const date = new Date(value);
  if (typeof value !== 'string' || !value.trim() || Number.isNaN(date.getTime())) return { label: 'Time unavailable', iso: undefined, title: undefined };
  return {
    label: new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'medium', ...(timeZone ? { timeZone } : {}) }).format(date),
    iso: date.toISOString(), title: `UTC: ${date.toISOString()}`,
  };
}
