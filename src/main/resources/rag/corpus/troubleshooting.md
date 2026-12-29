# Troubleshooting common issues

## The reset link expired

The password reset link is valid for 30 minutes. If it expired, return to the sign-in page and request a new link. An expired link cannot be reused. Check that the email address matches the account; aliases are not accepted for password reset.

## An invoice shows the wrong plan

Plan changes and invoice corrections follow different paths. A plan change takes effect immediately for upgrades and at renewal for downgrades. If the invoice shows the wrong plan or quantity after a change, send the invoice number to support. Do not pay the same invoice twice while support reviews it.

## API requests return status 429

Status 429 means the API key exceeded its rate limit. Read the Retry-After header and wait that many seconds before the next request. Retrying immediately can extend the block. Rate limits apply per API key and count reads and writes together. For bulk jobs, spread requests over the minute instead of sending them in one burst.

## Old support transcripts are missing

Support transcripts are kept for 90 days by default. An administrator can lower this retention period in Settings > Data. Deleted transcripts disappear from the active database within 24 hours and from backups within 30 days. Export files are separate and expire after 24 hours.
