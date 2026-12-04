# Config secrets (HITORRO-18)

No credentials are stored in `config/`. Files reference environment variables with `${NAME}`;
set these in the process environment (or a mounted secret exported before start). There is
**no default** — leave unset and the connection fails rather than using a built-in value.

| Variable | Used by |
|---|---|
| `HITORRO_DB_PASSWORD` | `database.json` (`defaultdb`), `hibernate.cfg.xml`, `hibernate.properties`, `dbscripts/create_and_grant.sql` |
| `HITORRO_H2_PASSWORD` | `database.json` (`h2file`) |
| `HITORRO_DERBY_PASSWORD` | `database.json` (`derbydb`) |
| `HITORRO_SMTP_PASSWORD` | `generalconfig.json` (`monitor.email.password`, SMTP mailbox) |
| `HITORRO_QUEUE_PASSWORD` | `queues.json` (`password`) |
| `HITORRO_QUEUE_ACCESS_KEY`, `HITORRO_QUEUE_SECRET_ACCESS_KEY` | `queues.json` (S3 queue) |

`dbscripts/create_and_grant.sql` is a template: substitute the variable, e.g.
`envsubst '${HITORRO_DB_PASSWORD}' < create_and_grant.sql | mysql ...` (keep `${database.name}` intact).

The in-memory `testdb` entry keeps an empty password (not a secret).

## Unverified assumptions (follow-up needed)
- **Env resolution is not verified.** No `${ENV}` lookup was found in this repo or in the resolved
  hitorro-core jar (`EnvCore` has no such resolver). If the owning config loaders (and Hibernate, for
  `hibernate.cfg.xml` / `hibernate.properties`) do not expand `${NAME}` from the environment, the literal
  text `${NAME}` is used as the password. The loader must be extended in the owning repo, or the values
  injected at deploy time (e.g. `envsubst` into a mounted copy of `config/`).
- `dbscripts/create_and_grant.sql` uses `${database.name}` as a framework placeholder; substitute only
  the `HITORRO_*` names so the two do not collide.

Keep local values in an untracked `.env` / `*.local.env` (gitignored); never commit them.

## SSH host key
`config/ssh/hostkey.ser` is no longer tracked and `config/ssh/` is gitignored. The SSH server
must generate its host key into that path on first start (a missing file is regenerated).
**Unverified:** the SSH server code is not in this repo; if it does not regenerate a missing key, telnetd/ssh will fail to start until that is added.

## CI
`.github/workflows/secret-scan.yml` runs gitleaks on every push/PR.
