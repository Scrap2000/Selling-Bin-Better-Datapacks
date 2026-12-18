# Selling Bin: Better datapacks

A NeoForge addon for WD's Selling Bin that gives datapack authors control over item prices and selling eligibility using item data, effects, enchantments and durability.

## Requirements
- Minecraft 1.21.1
- NeoForge 21.1.265 or later (declared minimum)
- WD's Selling Bin 2.0 or later, as a separate installed mod
- JEI or EMI is optional for recipe-viewer descriptions.

Install both mod JARs in the Minecraft `mods` directory. The addon does not require a separate expression-evaluator library. Install the addon on both client and server for multiplayer.

## Features
- Four independent processors with sequential pricing and selling restrictions
- Dynamic item data components, nested NBT paths, named inputs and wildcard projections
- Expressions, lookup tables, typed matching, logical conditions and list functions
- Custom descriptions, live Shift-hover placeholders, and JEI/EMI descriptions
- Read-only inspection and pricing commands, bounded parsing caches and configuration checks

## Documentation
- [Getting started](docs/Getting-Started.md)
- Processors: [NBT Reader](docs/Processors/NBT-Reader.md), [Effect](docs/Processors/Effect.md), [Enchantment](docs/Processors/Enchantment.md), [Durability](docs/Processors/Durability.md)
- [Mathematics](docs/Mathematics.md) · [Variables](docs/Variables.md) · [Matching operators](docs/Matching-Operators.md)
- [Price modes](docs/Price-Modes.md) · [Custom descriptions](docs/Custom-Descriptions.md)
- [Debug commands](docs/Debug-Commands.md) · [Troubleshooting](docs/Troubleshooting.md)
- [Example datapacks](examples/README.md) · [Changelog](CHANGELOG.md)

## Credits
Addon author listed in mod metadata: fntmanman. Created using MCreator. WD's Selling Bin is a separate required mod; credit its original author and link its official project page when publishing.

This documentation describes the tested V2.9 source, prepared for the V3.0 release. See the private release checklist before publishing.
