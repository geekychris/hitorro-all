# Config secrets (HITORRO-18)

No credentials are stored in `config/`. Files reference environment variables with `${NAME}`;
set these in the process environment (or a mounted secret exported before start). There is
**no default** — leave unset and the connection fails rather than using a built-in value.

| Variable | Used by |
|---|---|
| `HITORRO_DB_PASSWORD` | `database.json`, `generalconfig.json`, `hibernate.cfg.xml`, `hibernate.properties`, `dbscripts/create_and_grant.sql` |
| `HITORRO_QUEUE_PASSWORD` | `queues.json` (`password`) |
| `HITORRO_QUEUE_ACCESS_KEY`, `HITORRO_QUEUE_SECRET_ACCESS_KEY` | `queues.json` (S3 queue) |

`dbscripts/create_and_grant.sql` is a template: substitute the variable, e.g.
`envsubst '${HITORRO_DB_PASSWORD}' < create_and_grant.sql | mysql ...` (keep `${database.name}` intact).

Keep local values in an untracked `.env` / `*.local.env` (gitignored); never commit them.

## SSH host key
`config/ssh/hostkey.ser` is no longer tracked and `config/ssh/` is gitignored. The SSH server
must generate its host key into that path on first start (a missing file is regenerated).

## CI
`.github/workflows/secret-scan.yml` runs gitleaks on every push/PR.
