# Release checklist (maintainer)

- [ ] Set intended public version in MCreator and generated metadata. Current source declares `1.0.0`, not 3.0.
- [ ] Choose a license and update metadata (`Not specified` currently); do not assume a license for upstream code.
- [ ] Verify author credit and official WD's Selling Bin project links.
- [ ] Replace MCreator displayURL with actual project URL if desired.
- [ ] Export the JAR and test outside MCreator with Selling Bin installed separately.
- [ ] Test dedicated server and client connection, datapack reload, JEI and EMI independently.
- [ ] Confirm minimum versions in metadata; `build.gradle` was not included in the final source ZIP.
- [ ] Test example datapacks with intended mod versions and verify actual spoilage stage cutoff.
- [ ] Add screenshots and logo; publish only after verifying release metadata and dependencies.
- [ ] Review documentation against final release if code changes.

No Java changes are included. Documentation version labels are development milestones, not verified exported JAR metadata.
