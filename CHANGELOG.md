# Changelog

## [3.6.1](https://github.com/kolka213/Finanzminister/compare/v3.6.0...v3.6.1) (2026-12-21)


### Bug Fixes

* **security:** lock out password guessing and escape chart tooltip ([037e5dd](https://github.com/kolka213/Finanzminister/commit/037e5dd3c378b877e31bc56ed02f6ae8231bcdf7))
* **security:** lock out password guessing and escape chart tooltip ([3a22349](https://github.com/kolka213/Finanzminister/commit/3a22349a907ddb3ee851e0b7882b6aa2271384de))

## [3.6.0](https://github.com/kolka213/Finanzminister/compare/v3.5.0...v3.6.0) (2026-12-14)


### Features

* **account:** exclude accounts from net worth and forecast ([433d2e7](https://github.com/kolka213/Finanzminister/commit/433d2e7dc0a1248907cb6ebac57340050b711583))
* **account:** exclude accounts from net worth and forecast ([2fd671c](https://github.com/kolka213/Finanzminister/commit/2fd671c3ae6a151374e6f929d0eb5573cccacf86))
* **webui:** replace Angular favicon with Finanzminister icon ([80740ed](https://github.com/kolka213/Finanzminister/commit/80740ed6406453dec8ddb0aaab1bbf66a5d2baa4))

## [3.5.0](https://github.com/kolka213/Finanzminister/compare/v3.4.1...v3.5.0) (2026-12-12)


### Features

* **importer:** add Sparkasse credit card CSV import ([388a981](https://github.com/kolka213/Finanzminister/commit/388a9819cebd2c3cc1f00910d1e943bc58973575))
* **importer:** add Sparkasse credit card import ([40b6c62](https://github.com/kolka213/Finanzminister/commit/40b6c62c666ef2079156582ba2a491ed83e7fdb0))


### Bug Fixes

* **rule:** categorize Sparkasse salary booking text LOHN GEHALT as salary ([e7094c0](https://github.com/kolka213/Finanzminister/commit/e7094c04f2cd4b252c927e5bb23cda70c916865c))
* **rule:** categorize Sparkasse salary booking text LOHN GEHALT as salary ([65aff81](https://github.com/kolka213/Finanzminister/commit/65aff81d5ae1fbff2cbfecbfbfed7f75c95933f1))

## [3.4.1](https://github.com/kolka213/Finanzminister/compare/v3.4.0...v3.4.1) (2026-12-12)


### Bug Fixes

* **mcp:** allow null in output schemas for nullable fields ([b60a71b](https://github.com/kolka213/Finanzminister/commit/b60a71bf86b7cc1b692dd2d195e0e52db5cce3fc))

## [3.4.0](https://github.com/kolka213/Finanzminister/compare/v3.3.0...v3.4.0) (2026-12-11)


### Features

* **mcp:** add MCP endpoint with guard and account tools ([68a4261](https://github.com/kolka213/Finanzminister/commit/68a426129284f114adf295bc45b85bd073c226be))
* **mcp:** add refund link tools ([6a303d9](https://github.com/kolka213/Finanzminister/commit/6a303d927eb69d23704fa41a2f8b82e4a88dae0e))
* **mcp:** add report tools for cashflow, budgets, contracts, goals, forecast and portfolio ([10952b5](https://github.com/kolka213/Finanzminister/commit/10952b5d1cac76f33535ea28d015ff0a0b8d84ba))
* **mcp:** add rule suggestion and creation tools ([82f6324](https://github.com/kolka213/Finanzminister/commit/82f6324bbf59663b52ea3eaa47826149d6ffd68b))
* **mcp:** add transaction search and categorize tools ([1fd00ae](https://github.com/kolka213/Finanzminister/commit/1fd00ae2cc755c0368447a61707e64d748b12d79))
* **mcp:** MCP server for Claude Desktop and Claude Code ([866b270](https://github.com/kolka213/Finanzminister/commit/866b270fe37065a9e35bac88d60d933e04c44b90))


### Bug Fixes

* **mcp:** cap month ranges, reject empty ids and mark overwriting tools destructive ([79e7eb5](https://github.com/kolka213/Finanzminister/commit/79e7eb53690586ab6060af4b12f247c5ec7d21d1))
* **mcp:** name the missing id and block transfer rules on refund-linked transactions ([e172cca](https://github.com/kolka213/Finanzminister/commit/e172cca14272315e45d73137555008c64f63f11a))

## [3.3.0](https://github.com/kolka213/Finanzminister/compare/v3.2.2...v3.3.0) (2026-12-11)


### Features

* **portfolio:** fetch security prices from EODHD with the user's own API key ([38b0240](https://github.com/kolka213/Finanzminister/commit/38b0240578cd57429b11f0a5f72bd3fc588b0c4b))
* **portfolio:** fetch security prices from EODHD with the user's own API key ([1319842](https://github.com/kolka213/Finanzminister/commit/1319842e39dab5a9d51e6c4d6e49dba3f02e2821))
* **refund:** link refunds to advanced expenses ([f02cdac](https://github.com/kolka213/Finanzminister/commit/f02cdaca0c6c9d0b388ccab329a83bbc6c7afa8a))
* **refund:** link refunds to advanced expenses ([1b340ec](https://github.com/kolka213/Finanzminister/commit/1b340ec503df217af564e6dadcda941ac40b1b05))


### Bug Fixes

* **portfolio:** run price refreshes one at a time ([5873ba5](https://github.com/kolka213/Finanzminister/commit/5873ba56239eea530dbb98b534aca146c967675c))
* **refund:** reject transfers between own accounts in refund links ([9918a13](https://github.com/kolka213/Finanzminister/commit/9918a135b1aaf3ee1524c3d94725e1ccdec9c32c))
* **refund:** use createStatement instead of deprecated executeUpdate ([69bf87e](https://github.com/kolka213/Finanzminister/commit/69bf87e51174a23266e10b0655e510880c9e16a5))

## [3.2.2](https://github.com/kolka213/Finanzminister/compare/v3.2.1...v3.2.2) (2026-12-07)


### Bug Fixes

* **portfolio:** drop sold positions from the portfolio ([174911f](https://github.com/kolka213/Finanzminister/commit/174911ffd4cc18e0edb34f4c74066894dc95448e))

## [3.2.1](https://github.com/kolka213/Finanzminister/compare/v3.2.0...v3.2.1) (2026-12-06)


### Bug Fixes

* **booking:** leave transfers out of booking list totals ([1e30bcd](https://github.com/kolka213/Finanzminister/commit/1e30bcdfb284c86711171082d086c63c0289a3fa))
* **dashboard:** keep uncategorized debits in the category spending ([c8933e9](https://github.com/kolka213/Finanzminister/commit/c8933e9b18aaf0f566d5dbce42978139d22fcfd2))

## [3.2.0](https://github.com/kolka213/Finanzminister/compare/v3.1.0...v3.2.0) (2026-12-06)


### Features

* **app:** show release version at the bottom of the sidebar ([a699326](https://github.com/kolka213/Finanzminister/commit/a6993267b2a472e50b586c2343697b27cc24844c))
* **app:** show release version at the bottom of the sidebar ([369a194](https://github.com/kolka213/Finanzminister/commit/369a19428ad13690999673604d6c824afc16d64a))
* **docker:** add upgrade script for docker run setups ([d3f489d](https://github.com/kolka213/Finanzminister/commit/d3f489d04f8e64c0590f534cffe6336791c9d18e))
* **docker:** add upgrade script for docker run setups ([de512e6](https://github.com/kolka213/Finanzminister/commit/de512e6522322f7e1ece444e14c8c6a8625f1aa3))


### Bug Fixes

* **web:** revalidate index.html so browsers load new bundles after an update ([ccb6144](https://github.com/kolka213/Finanzminister/commit/ccb61449d6265a800576bec2bd47734939cc148d))
* **web:** revalidate index.html so browsers load new bundles after an update ([10c739c](https://github.com/kolka213/Finanzminister/commit/10c739c4596e0e1fdfc8ae09f8cae5e70f1882fc))

## [3.1.0](https://github.com/kolka213/Finanzminister/compare/v3.0.0...v3.1.0) (2026-12-06)


### Features

* **importer:** add VR Bank CSV import ([70ad1e0](https://github.com/kolka213/Finanzminister/commit/70ad1e0f4e4d5bf5dedb9d7f228cd5f8b039536d))

## [3.0.0](https://github.com/kolka213/Finanzminister/compare/v2.1.1...v3.0.0) (2026-12-05)


### ⚠ BREAKING CHANGES

* **security:** the app and API now require a login.

### Features

* automate versioning and scheduled releases with Release Please ([36fc9e5](https://github.com/kolka213/Finanzminister/commit/36fc9e5244f755c7852cd4655bf748f85f29a51e))
* automate versioning and scheduled releases with Release Please ([9c7d2b1](https://github.com/kolka213/Finanzminister/commit/9c7d2b15f135a49319605a26b7918334b348445d))
* **forecast:** add balance forecast ([fb62f1b](https://github.com/kolka213/Finanzminister/commit/fb62f1b3af087cb6b84bbd89f0a1808b6d112901))
* **portfolio:** add portfolio holdings and net worth over time ([6369d08](https://github.com/kolka213/Finanzminister/commit/6369d0841f0296aed6dc85950ac9ef92e7852927))
* **savings:** add savings goals ([#22](https://github.com/kolka213/Finanzminister/issues/22)) ([dfff098](https://github.com/kolka213/Finanzminister/commit/dfff098aa93cc7a69f3fe218d663fef66b07d259))
* **security:** add HTTP Basic login with per-user data ([b4a15a8](https://github.com/kolka213/Finanzminister/commit/b4a15a87a3077635ba148664a78dc213d82afd8b))


### Bug Fixes

* **build:** keep JaCoCo data files out of the project root ([50767ba](https://github.com/kolka213/Finanzminister/commit/50767bab8015cf90b3bd55ab289421e8a1d92040))
* **build:** keep JaCoCo data files out of the project root ([1a2caea](https://github.com/kolka213/Finanzminister/commit/1a2caea6702087b389c8c1eb98450b3087b1185b))
* **ci:** attach release JARs despite immutable releases ([9c13133](https://github.com/kolka213/Finanzminister/commit/9c131333b50b17a1f97aa51425794fd1825e27bb))
* **ci:** attach release JARs despite immutable releases ([ec3e93d](https://github.com/kolka213/Finanzminister/commit/ec3e93dc2ed582c52ddacf6a5bfa0f94280729d4))
* **docker:** publish linux/arm64 images alongside amd64 ([be0086e](https://github.com/kolka213/Finanzminister/commit/be0086e3dbb1bb7cca5df6a68928a9d75a9a19cb))
* **portfolio:** renumber migration to V9 after savings goals ([7b2e2e9](https://github.com/kolka213/Finanzminister/commit/7b2e2e9cd4866ec81c2ea13487392dcfdcebd002))
* **security:** reject cross-site changing requests ([c337e6e](https://github.com/kolka213/Finanzminister/commit/c337e6ef9b4dc1c25bbd80a2e04c5845d6a333d7))

## [2.1.1](https://github.com/kolka213/Finanzminister/compare/v2.1.0...v2.1.1) (2026-12-05)


### Bug Fixes

* **docker:** publish linux/arm64 images alongside amd64 ([be0086e](https://github.com/kolka213/Finanzminister/commit/be0086e3dbb1bb7cca5df6a68928a9d75a9a19cb))

## [2.1.0](https://github.com/kolka213/Finanzminister/compare/v2.0.0...v2.1.0) (2026-12-05)


### Features

* **forecast:** add balance forecast ([fb62f1b](https://github.com/kolka213/Finanzminister/commit/fb62f1b3af087cb6b84bbd89f0a1808b6d112901))
* **portfolio:** add portfolio holdings and net worth over time ([6369d08](https://github.com/kolka213/Finanzminister/commit/6369d0841f0296aed6dc85950ac9ef92e7852927))
* **savings:** add savings goals ([#22](https://github.com/kolka213/Finanzminister/issues/22)) ([dfff098](https://github.com/kolka213/Finanzminister/commit/dfff098aa93cc7a69f3fe218d663fef66b07d259))


### Bug Fixes

* **portfolio:** renumber migration to V9 after savings goals ([7b2e2e9](https://github.com/kolka213/Finanzminister/commit/7b2e2e9cd4866ec81c2ea13487392dcfdcebd002))

## [2.0.0](https://github.com/kolka213/Finanzminister/compare/v1.1.0...v2.0.0) (2026-12-04)


### ⚠ BREAKING CHANGES

* **security:** the app and API now require a login.

### Features

* **security:** add HTTP Basic login with per-user data ([b4a15a8](https://github.com/kolka213/Finanzminister/commit/b4a15a87a3077635ba148664a78dc213d82afd8b))


### Bug Fixes

* **build:** keep JaCoCo data files out of the project root ([50767ba](https://github.com/kolka213/Finanzminister/commit/50767bab8015cf90b3bd55ab289421e8a1d92040))
* **build:** keep JaCoCo data files out of the project root ([1a2caea](https://github.com/kolka213/Finanzminister/commit/1a2caea6702087b389c8c1eb98450b3087b1185b))
* **security:** reject cross-site changing requests ([c337e6e](https://github.com/kolka213/Finanzminister/commit/c337e6ef9b4dc1c25bbd80a2e04c5845d6a333d7))

## [1.1.0](https://github.com/kolka213/Finanzminister/compare/v1.0.1...v1.1.0) (2026-12-04)


### Features

* automate versioning and scheduled releases with Release Please ([36fc9e5](https://github.com/kolka213/Finanzminister/commit/36fc9e5244f755c7852cd4655bf748f85f29a51e))
* automate versioning and scheduled releases with Release Please ([9c7d2b1](https://github.com/kolka213/Finanzminister/commit/9c7d2b15f135a49319605a26b7918334b348445d))


### Bug Fixes

* **ci:** attach release JARs despite immutable releases ([9c13133](https://github.com/kolka213/Finanzminister/commit/9c131333b50b17a1f97aa51425794fd1825e27bb))
* **ci:** attach release JARs despite immutable releases ([ec3e93d](https://github.com/kolka213/Finanzminister/commit/ec3e93dc2ed582c52ddacf6a5bfa0f94280729d4))

## [1.0.1](https://github.com/kolka213/Finanzminister/compare/v1.0.0...v1.0.1) (2026-12-04)


### Bug Fixes

* **ci:** attach release JARs despite immutable releases ([9c13133](https://github.com/kolka213/Finanzminister/commit/9c131333b50b17a1f97aa51425794fd1825e27bb))
* **ci:** attach release JARs despite immutable releases ([ec3e93d](https://github.com/kolka213/Finanzminister/commit/ec3e93dc2ed582c52ddacf6a5bfa0f94280729d4))

## 1.0.0 (2026-12-04)


### Features

* automate versioning and scheduled releases with Release Please ([36fc9e5](https://github.com/kolka213/Finanzminister/commit/36fc9e5244f755c7852cd4655bf748f85f29a51e))
* automate versioning and scheduled releases with Release Please ([9c7d2b1](https://github.com/kolka213/Finanzminister/commit/9c7d2b15f135a49319605a26b7918334b348445d))
