# Public development workflow

Use [dynamic-inventory](https://github.com/gisi1037/dynamic-inventory) for
development, pull requests, and releases.

Use `main` for stable development and short-lived branches for individual changes.
Use `codex/daily-development` for GTNH nightly compatibility work. Tag published
Dynamic Inventory releases and record their supported GTNH versions. Create a
maintenance branch such as `release/gtnh-2.9.x` when that pack line needs independent
fixes after `main` moves on.

Keep local test runs, raw reports, screenshots, launch records, personal settings,
and private planning documents outside public commits. Review the staged changes
for credentials and personal data before publishing.

Run focused checks for routine changes and report their scope. Broader release
claims require the corresponding artifact-specific compatibility evidence; a local
preview or build check is not full-pack qualification. Do not run the entire suite
for every push unless requested or needed to resolve a specific risk.
