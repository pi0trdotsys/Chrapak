# Contributing

*Po polsku w skrócie: tytuł PR musi być w formacie Conventional Commits (`feat:`, `fix:`...), bo z niego powstaje wersja i changelog; przed PR uruchom lokalnie komendy z CI.*

## PR title = commit message

PRs are squash-merged, so the **PR title becomes the commit** on `main`. [release-please](https://github.com/googleapis/release-please) reads those commits to build `CHANGELOG.md` and to pick the next version. The `PR title` check fails if the title is not a [Conventional Commit](https://www.conventionalcommits.org/):

`feat:`, `fix:`, `perf:`, `docs:`, `ci:`, `chore:`, `refactor:`, `test:` - for example `fix: nap detection ignores short silences`. Add `!` (`feat!: ...`) or a `BREAKING CHANGE:` footer for a breaking change.

## What triggers a release

| Type | Effect |
| --- | --- |
| `feat` | minor bump |
| `fix` | patch bump |
| `feat!` / `BREAKING CHANGE:` | major bump |
| `perf`, `docs`, `ci`, `chore`, `refactor`, `test` | no release |

After a releasable commit lands on `main`, the `Release Please` workflow opens (and keeps updating) a release PR. The workflow adds one extra commit that raises `versionCode`. Merging the release PR creates the tag and GitHub release and runs the signed APK build ([`android-release.yml`](.github/workflows/android-release.yml)). Nobody edits `versionName`, `.release-please-manifest.json` or `CHANGELOG.md` by hand. A short note is also in the [README](README.md#contributing).

## Checks before a PR

Same as CI ([`web-ci.yml`](.github/workflows/web-ci.yml) for the mockup, [`android-release.yml`](.github/workflows/android-release.yml) for the app):

```bash
# web mockup
bun install --frozen-lockfile
bun run lint
bun run test
bun run build

# Android app (JDK 17+, see android/README.md)
cd android
./scripts/fetch-yamnet.sh
./gradlew -q :app:testDebugUnitTest
```

Never commit keystores, `local.properties` or other secrets.
