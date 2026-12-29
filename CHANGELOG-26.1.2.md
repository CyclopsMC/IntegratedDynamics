# Changelog for Minecraft 26.1.2
All notable changes to this project will be documented in this file.

<a name="26.1.2-1.38.3"></a>
## [26.1.2-1.38.3](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.38.2...26.1.2-1.38.3) - 2026-12-29 07:39:30


### Fixed
* Fix slot properties of recipes in lists not being editable in LP, Closes #1857 (#1859)
* Fix isOpaque operator crash on cables with ray trace handlers (#1855)
* Fix JEI recipe transfer putting empty buckets in LP fluid slots (#1860), Closes #1858

<a name="26.1.2-1.38.2"></a>
## [26.1.2-1.38.2](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.38.1...26.1.2-1.38.2) - 2026-12-26 15:08:37 +0100


### Changed
* Let unbound monodirectional connectors look for a target only once (#1848)
  This improves performance of network updates
* Make info book larger for bigger screens (#1849)

### Fixed
* Fix network elements still being included in old networks after reload (#1853), Closes #1851
* Fix positions staying disabled after their filter rejected an extraction (#1843)
* Fix network diagnostics discarding durations on network changes (#1839)
* Fix networks keeping positions that were taken over while unloaded, Closes #1851

<a name="26.1.2-1.38.1"></a>
## [26.1.2-1.38.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.38.0...26.1.2-1.38.1) - 2026-12-24 09:57:57 +0100


### Fixed
* Fix rare crash when moving or breaking cables with parts in Sable (#1836), Closes #1835

<a name="26.1.2-1.38.0"></a>
## [26.1.2-1.38.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.37.3...26.1.2-1.38.0) - 2026-12-21 12:38:39 +0100


### Added
* Add GUI to Energy Batteries for absorption, priority, and channel (#1822)
* Add API for elements that position their own block in a network (#1817)
  This is needed for avoiding batteries being added multiple times (by cable and by interface).
* Add base classes for fill-level block renderers and capacity combination recipes (#1813)
* Add translations through Crowdin (#1832)

### Changed
* Observe change-emitting storages without polling (#1812) (for new Integrated Storage mod)

### Fixed
* Fix network quantities overflowing quantity past the long range (#1824)
* Require at least CommonCapabilities 2.12.0
* Fix Energy Battery GUI not opening with held item (#1831)
* Fix network snapshots accumulating in networks.dat (#1828), Closes #1827

<a name="26.1.2-1.37.3"></a>
## [26.1.2-1.37.3](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.37.2...26.1.2-1.37.3) - 2026-12-16 10:27:57 +0100


### Added
* Allow cable ray trace handlers to transform rays into block space (#1808), Related to #1805

### Fixed
* Enable Sable cable ray tracing without Create Aeronautics, Closes CyclopsMC/IntegratedDynamics#1805
* Support rotated Sable sub-levels in cable ray tracing
* Fix crash when loading list variables in the Logic Programmer (#1807), Closes #1806

<a name="26.1.2-1.37.2"></a>
## [26.1.2-1.37.2](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.37.1...26.1.2-1.37.2) - 2026-12-13 14:18:47 +0100


### Fixed
* Fix NBT subset operator crash for lists of non-compound tags (#1799), Closes #1798
* Fix missing textures for aspects added by Integrated Dynamics Compat (#1797), Closes #1796

<a name="26.1.2-1.37.1"></a>
## [26.1.2-1.37.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.37.0...26.1.2-1.37.1) - 2026-11-15 10:43:47 +0100


### Fixed
* Validate aspect property values from the client on the server, Fixes GHSA-gc7v-g8hv-rjc5
* Clamp Delay capacity to maxHistoryCapacity on the server, Fixes GHSA-xwwj-rxwx-g6p8
* Only accept labels for the variable in the open labeller, Fixes GHSA-5q4r-pm24-r4r2
* Remove unused LogicProgrammerValueTypeSlottedValueChangedPacket, Fixes GHSA-397c-mj7g-rxhx
* Require diagnostics permission for teleport and subscribe packets, Fixes GHSA-pq4q-47f6-hpjx and GHSA-8mq2-856j-f89w

<a name="26.1.2-1.37.0"></a>
## [26.1.2-1.37.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.36.3...26.1.2-1.37.0) - 2026-11-09 16:49:23 +0100


### Added
* Add Expressions support to the Logic Programmer (#1766)
  This allows constant values and multiple nested operators
  to be combined within a single variable card, without having
  to combine multiple variable cards.
  These expressions can either be created through the existing
  Logic Programmer interface, or they can be written in a text-form
  for easy exchange across worlds and players.

### Fixed
* Fix non-ticking parts not re-attaching to network after chunk reloads (#1786), Closes #1785
* Fix labels not being saved in singleplayer (#1784)

<a name="26.1.2-1.36.3"></a>
## [26.1.2-1.36.3](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.36.2...26.1.2-1.36.3) - 2026-10-31 16:31:28 +0100


### Fixed
* Fix recipe transfer to recipe entries in LP lists (#48), Closes #1771
* Fix list value type resetting when returning from JEI (#1773), Required for #1772
* Fix server crash when removing a part while its gui is open (#1770), Closes #1769

<a name="26.1.2-1.36.2"></a>
## [26.1.2-1.36.2](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.36.1...26.1.2-1.36.2) - 2026-10-17 08:44:10 +0200


### Added
* Add Menril Berries to c:foods/berry tag (#1762), Closes #1761

<a name="26.1.2-1.36.1"></a>
## [26.1.2-1.36.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.36.0...26.1.2-1.36.1) - 2026-10-11 16:20:26 +0200


### Fixed
* Fix chunk unloads loading neighbouring chunks via cable setRemoved (#1764), Closes #1763

<a name="26.1.2-1.36.0"></a>
## [26.1.2-1.36.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.35.1...26.1.2-1.36.0) - 2026-10-03 15:06:39 +0200


### Added
* Enable encoding and decoding of all values (#1737)
  This introduces operators to encode any possible value into a string,
  and decode the string again into a value.
  This is useful to share values across worlds.
  The materializer also has a button to export an encoded value.
  A compressed encoding also exists.
  Closes #674
* Add a tutorial on saving state with the Delayer (#1744), Closes #613
* Make Menril wood variants burn into charcoal (#1748)

### Changed
* Stop ticking cables without parts (#1753)
  This significantly improves server performance on large networks
  containing many cables without attached parts.
  Closes #336
* Avoid capability lookups in cable light emission to improve FPS
* Skip cable block entity renderer for cables without overlays to improve FPS.
* Fix cable quads being meshed once per model side to improve FPS

### Fixed
* Fix variable copying not properly taking over labels (#1742)
  This also fixes a conflict with recipe clearing when shift-clicking.
  Closes #725
* Fix stripped Menril log and wood not smelting into charcoal (#1749)
* Remove redundant Menril log charcoal recipes (#1747), Closes #1746

<a name="26.1.2-1.35.1"></a>
## [26.1.2-1.35.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.35.0...26.1.2-1.35.1) - 2026-09-19 09:06:04 +0200


### Added
* Re-enable The One Probe support

### Fixed
* Fix client crash when looking at a proxy with Jade

<a name="26.1.2-1.35.0"></a>
## [26.1.2-1.35.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.34.1...26.1.2-1.35.0) - 2026-09-11 21:37:13 +0200


### Added
* Allow part configurations to be copied and pasted with the Wrench (#1721)
  This adds 3 new copy modes: all, settings, and aspect.
  Closes #859
* Let insert pre-consumers see what part of an insertion is still unclaimed (#1724)
  Required for CyclopsMC/IntegratedCrafting#230

### Changed
* Hash a prototype once per index position update (#1725)
  This improves performance of the IngredientPositionsIndex.

<a name="26.1.2-1.34.1"></a>
## [26.1.2-1.34.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.34.0...26.1.2-1.34.1) - 2026-09-05 13:42:45 +0200


### Added
* Allow aspect settings to be determined by variables (#1707)
* Return to part gui when pressing escape in part sub-guis (#1713), Closes CyclopsMC/IntegratedTunnels#278
* Show modified aspect property values in tooltip (#1706), Closes #1704
* Add translations through Crowdin

### Changed
* Make tooltip text color on erroring aspect variables red
* Improve overall performance
  * Skip part path elements for cable sides without a part
  * Resolve the priorities compared in compareTo with a single container lookup
  * Compare part network elements of the same part type by identity
  * Resolve the part priority, channel and id with a single container lookup
  * Resolve the part state only once per part network element operation
  * Only re-initialize distinct networks when a cable is removed
  * Classify the ingredient index positions map, Closes #1412
  * Track the non-empty positions of the ingredient index
  * Iterate ingredient index positions lazily
  * Resolve exact ingredient position lookups with a direct lookup

### Fixed
* Fix cables staying behind in their network when moved by contraption mods (#1717), Closes #1716
* Fix writer part aspects not activating during network initialization (#1710)
* Fix materialization of piped operators (#1705), Closes #1703

<a name="26.1.2-1.34.0"></a>
## [26.1.2-1.34.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.9...26.1.2-1.34.0) - 2026-08-24 19:38:51 +0200


### Added
* Allow add-ons to make their ingredients draggable into the logic programmer (#41)
  Required for CyclopsMC/IntegratedMekanism#9
* Add Crystalized Menril stonecutter recipes (#1698)

### Changed
* Auto-save part settings and offsets when closing the gui (#1700), Refs CyclopsMC/IntegratedTunnels#161

### Fixed
* Fix writer parts breaking after world restart, Closes #1628, Closes #1697

<a name="26.1.2-1.33.9"></a>
## [26.1.2-1.33.9](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.8...26.1.2-1.33.9) - 2026-08-01 10:37:39 +0200


### Fixed
* Fix facade rendering being incompatible with ModernFix dynamic resources, Closes #1690

<a name="26.1.2-1.33.8"></a>
## [26.1.2-1.33.8](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.7...26.1.2-1.33.8) - 2026-07-29 14:23:01 +0200


### Changed
* Restore REI support

<a name="26.1.2-1.33.7"></a>
## [26.1.2-1.33.7](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.6...26.1.2-1.33.7) - 2026-07-20 05:57:48 +0200


### Added
* Add translations through Crowdin (#1681)
* Add stripped Menril logs to vanilla `logs` and `logs_that_burn` tags (#1685), Closes #1684

### Fixed
* Fix autocrafting result detection on hopper insertion to importer

The problem was that IngredientChannelAdapterWrapperSlotted did not make
use of the IIngredientChannelInsertPreConsumers yet, which is the one
being used when external blocks such as hoppers directly push to network
components. Now, it does, similar to IngredientChannelAdapter.

Closes CyclopsMC/IntegratedCrafting#207

<a name="26.1.2-1.33.6"></a>
## [26.1.2-1.33.6](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.5...26.1.2-1.33.6) - 2026-07-13 18:54:41 +0200


### Added
* Add french translation file (#1678)

### Fixed
* Fix Player NBT data not being readable with operator

<a name="26.1.2-1.33.5"></a>
## [26.1.2-1.33.5](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.4...26.1.2-1.33.5) - 2026-06-24 19:53:17 +0200


### Changed
* Show network diagnostics messages in chat

### Fixed
* Fix full blocks not rendering at full size in Squeezer

<a name="26.1.2-1.33.4"></a>
## [26.1.2-1.33.4](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.3...26.1.2-1.33.4) - 2026-06-18 19:58:11 +0200


### Fixed
* Fix broken Jade compat on cables, Closes CyclopsMC/IntegratedDynamics-Compat#40

<a name="26.1.2-1.33.3"></a>
## [26.1.2-1.33.3](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.2...26.1.2-1.33.3) - 2026-06-16 16:39:30 +0200


### Fixed
* Initialize battery energy data component to zero, CyclopsMC/IntegratedCrafting#202

<a name="26.1.2-1.33.2"></a>
## [26.1.2-1.33.2](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.1...26.1.2-1.33.2) - 2026-05-30 10:24:52 +0200


### Fixed
* Fix network reload when a machine state is changed

This could cause issues where multiple instances of internal network
states could be created, that are conflicting.
Concretely, this fixes autocrafting issues where outputs from Mechanical
machines could not be detected, as it coincided with a machine state
change.

Closes CyclopsMC/IntegratedCrafting#199

<a name="26.1.2-1.33.1"></a>
## [26.1.2-1.33.1](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.33.0...26.1.2-1.33.1) - 2026-05-22 11:31:20 +0200


### Added
* Add translations through Crowdin

### Fixed
* Fix parts not being directly placeable opposite to other parts

<a name="26.1.2-1.33.0"></a>
## [26.1.2-1.33.0](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.32.13...26.1.2-1.33.0) - 2026-05-04 16:37:42 +0200


### Added
* Add translations through Crowdin (#1671)
* Update Refined Storage compat to v2, Closes CyclopsMC/IntegratedDynamics#1544

<a name="26.1.2-1.32.13"></a>
## [26.1.2-1.32.13](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.32.12...26.1.2-1.32.13) - 2026-05-02 20:40:51 +0200


### Fixed
* Fix Crafting Interface crash on Mechanical Drying Basin, Closes CyclopsMC/IntegratedCrafting#197

<a name="26.1.2-1.32.12"></a>
## [26.1.2-1.32.12](https://github.com/CyclopsMC/IntegratedDynamics/compare/26.1.2-1.32.11...26.1.2-1.32.12) - 2026-04-28 19:44:46 +0200


### Fixed
* Fix incorrect position of channel disabled tooltip in Integrated Crafting

<a name="26.1.2-1.32.11"></a>
## [26.1.2-1.32.11] - 2026-04-23 20:21:26 +0200


Initial 26.1.2 release
