# Troubleshooting

- No processor effect: confirm the namespace, data-map path, enabled datapack (`/datapack list enabled`), and `/reload`. Use `price` and `validate`; an empty processor may indicate an unresolved ID.
- JSON error: inspect `logs/latest.log` for datapack decoding messages. All mathematical formulas must be strings, not JSON numbers.
- Missing component: inspect an actual item with `/betterdatapacks inspect`. Not every component has a persistent codec, and some require registry access.
- Unexpected price: check global multiplier, stack count, processor order, mode, fallback branches, and per-item rounding. A missing branch is not equivalent to explicit `"0"`.
- Unexpected rejection: use `price` and `validate`. Invalid evaluated selling expressions reject the item; nonpositive prices also prevent placement.
- List error: verify path, data type and homogeneous wildcard output. Empty lists differ from missing lists.
- Custom text: hold Shift for live values. Generic recipe descriptions do not resolve item placeholders. Very long descriptions may be truncated to fit.
- Performance: inspect cache statistics; caches reuse instructions but never freeze dynamic values. Actual performance gains depend on workload.
- Multiplayer: install compatible versions on client and server. Dedicated-server and exported-JAR compatibility should be verified before release.

Report problems with the mod versions, exact item data, datapack JSON, relevant log excerpt and reproduction steps. Do not share unrelated personal information.
