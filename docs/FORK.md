# Fork workflow

Eupheme is its own app (name, app id, icon, signing key, versions) kept as a git fork of NovaDial, so NovaDial's fixes and translations can still be merged.

| Branch | Is |
|---|---|
| `main` | Eupheme. Releases are tagged here (`v0.1.4`) |
| `upstream-main` | A copy of NovaDial's `main`, never changed by hand |
| `feature/*`, `fix/*` | Work in progress |

## Everyday work

New work goes on a branch from `main` and is merged back into `main`, one commit per change.

## Taking NovaDial's changes

```sh
git fetch upstream
git switch upstream-main && git merge --ff-only upstream/main
git switch main && git merge upstream-main
```

Conflicts are usually in files both sides changed; keep both behaviours. `README.md` and `CHANGELOG.md` keep Eupheme's version.

## Sending a fix to NovaDial

A fix that helps every NovaDial user goes on a branch from `upstream-main`, with no Eupheme name, icon or app id, and becomes a pull request to NovaDial. It is merged into `main` as well, so Eupheme has it before NovaDial does.

## Releasing

1. Raise `VERSION_NAME` and `VERSION_CODE` in `gradle.properties` and add a `CHANGELOG.md` entry.
2. Build: `./gradlew assembleCoreRelease` with the `SIGNING_*` environment variables set to the release key.
3. Tag `vX.Y.Z` on `main`, push it, and attach the APK to a GitHub release.
