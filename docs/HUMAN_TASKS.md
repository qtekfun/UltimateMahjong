# Tasks for the owner

- [ ] Create the signing key and the four repository secrets listed in `docs/RELEASING.md`, following your private key
      notes. Needed before a signed release.
- [ ] After the CI checks have run once on `master`, protect the branch:

```bash
gh api -X PUT repos/qtekfun/UltimateMahjong/branches/master/protection --input - <<'JSON'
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

- [ ] **Phase 5 device test** (version 0.6.0) on the Pixel 8 and the OPPO Find X9 Ultra. Report:
  - Smoothness when zooming, panning and removing tiles, with a 144-tile level.
  - Whether every face is legible without zoom, and whether layers are easy to tell apart.
  - Whether taps hit the tile you meant.
  - How long a new level takes to appear at difficulty 5, 40 and 150.
  - How long a hint takes. A debug build logs it: `adb logcat -s Game:D`.
  - Anything else that feels wrong.
