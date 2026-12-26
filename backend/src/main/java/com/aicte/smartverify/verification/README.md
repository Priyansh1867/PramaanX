# Verification Module (Owner: M4)

Checks a submitted document against an authorised source (QR code, digital signature, official API or portal, or manual confirmation).

## Packages
`controller` / `service` / `repository` / `entity` / `dto`

## Statuses
| Status | Meaning |
|---|---|
| VERIFIED | An authorised source confirmed the details |
| MISMATCH_DETECTED | The source returned different details |
| EXPIRED | The source shows the document is no longer valid |
| VERIFICATION_PENDING | Check not completed yet |
| SOURCE_UNAVAILABLE | The source could not be reached |
| MANUAL_REVIEW_REQUIRED | Automated check is not possible or inconclusive |

## Principles
- An unavailable source is never treated as VERIFIED.
- Every check records the source, timestamp and result.
- Results are advisory. Authorised officials make the final decision.

## Endpoints used by the screens
- `POST /api/verification/{documentId}/stored`: check the uploaded file (ownership checked).
- `GET /api/verification/{documentId}/history`: history tab.
- `GET /api/verification/manual-review-queue`: review queue (ADMIN, OFFICER).

## Limits
- QR codes are read from PNG and JPG only; PDFs go to manual review.
