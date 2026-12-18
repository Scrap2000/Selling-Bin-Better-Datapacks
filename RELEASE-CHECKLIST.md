# Release checklist (maintainer)

- [X] Set intended public version in MCreator and generated metadata. Current source declares `1.0.0`, not 3.0.
- [X] Choose a license and update metadata (`Not specified` currently); do not assume a license for upstream code.
- [X] Verify author credit and official WD's Selling Bin project links.
- [X] Replace MCreator displayURL with actual project URL if desired.
- [X] Export the JAR and test outside MCreator with Selling Bin installed separately.
- [X] Test dedicated server and client connection, datapack reload, JEI and EMI independently.
- [ ] Confirm minimum versions in metadata; `build.gradle` was not included in the final source ZIP.
- [X] Test example datapacks with intended mod versions and verify actual spoilage stage cutoff.
- [ ] Add screenshots and logo; publish only after verifying release metadata and dependencies.
- [ ] Review documentation against final release if code changes.

No Java changes are included. Documentation version labels are development milestones, not verified exported JAR metadata.
