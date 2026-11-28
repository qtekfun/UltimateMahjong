# Tasks for the owner

- [ ] Create the signing key and the four repository secrets listed in `docs/RELEASING.md`, following your private key
      notes. Needed before a signed release.
- [ ] After the CI checks have run once on `main`, protect the branch:

```bash
gh api -X PUT repos/qtekfun/UltimateMahjong/branches/main/protection --input - <<'JSON'
{
  "required_status_checks": {
    "strict": true,
    "contexts": ["quality", "test", "golden", "build", "permissions", "bench-smoke"]
  },
  "enforce_admins": false,
  "required_pull_request_reviews": null,
  "restrictions": null
}
JSON
```
