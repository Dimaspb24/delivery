# GitHub Issues

Track Delivery issues and specs in `Dimaspb24/delivery`. Use the GitHub connector where supported or `gh` from this checkout.

- Read a ticket with `gh issue view <number> --json number,title,body,labels,comments`.
- List open tickets with `gh issue list --state open`.
- Publish a ticket with `gh issue create --title "..." --body-file <file>`.
- Use GitHub's issue dependencies for blockers and sub-issues for a parent/child relationship.
- Consult `triage-labels.md` before applying triage labels.

**PRs as a request surface: no.**
