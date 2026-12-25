# Changelog

## [1.11.1](https://github.com/pi0trdotsys/Chrapak/compare/v1.11.0...v1.11.1) (2026-12-25)


### Bug Fixes

* **android:** the quick settings tile works on Android 8 to 13 ([ce20e99](https://github.com/pi0trdotsys/Chrapak/commit/ce20e990ea66c10e81fe721288c6a55b79e84570))
* **android:** the quick settings tile works on Android 8 to 13 ([24484fd](https://github.com/pi0trdotsys/Chrapak/commit/24484fd9297aba24241083d256aed539b333816a))

## [1.11.0](https://github.com/pi0trdotsys/Chrapak/compare/v1.10.0...v1.11.0) (2026-12-24)


### Features

* **detection:** a visible line between loud breathing and snoring ([644fe16](https://github.com/pi0trdotsys/Chrapak/commit/644fe168429fb05cac3a1e6d6a6b7da3cd0e4846))
* **detection:** night diagnostics and a one-night diagnostic mode ([a470b83](https://github.com/pi0trdotsys/Chrapak/commit/a470b8344ae30f61dfff675ad80d248f04ce1a46))
* **detection:** night diagnostics, interruption log and mic recovery ([350fd5f](https://github.com/pi0trdotsys/Chrapak/commit/350fd5f00c2f9d8c87cc0a0c328bd81474f7c283))
* **diagnostics:** what the model heard, and a morning nudge ([bb8c2c4](https://github.com/pi0trdotsys/Chrapak/commit/bb8c2c46c7d5a5737fb5ce77af616685bc49f59e))
* **notifications:** a fuller night summary and a critical charger alarm ([63d0293](https://github.com/pi0trdotsys/Chrapak/commit/63d0293571dcc1fe831dcd5ce3ddcb1f85e7cbf3))
* **report:** delete a night, drop short empty sessions, survive mic failures ([46bf137](https://github.com/pi0trdotsys/Chrapak/commit/46bf137c4925bdba0c85a912a48283e5ce3a2ec9))
* speak English as well as Polish ([cef6e4d](https://github.com/pi0trdotsys/Chrapak/commit/cef6e4d1dc5b9182661d46fdae19dd0284eedd48))
* **ui:** animated splash screen with the studio logo ([a82e1aa](https://github.com/pi0trdotsys/Chrapak/commit/a82e1aafdb738e8b91c6ae4c7541b2b3a496157e))
* **updates:** install new versions from inside the app ([1517b78](https://github.com/pi0trdotsys/Chrapak/commit/1517b7834b459e665f98d5f3a1b93b6090952eeb))
* **updates:** notify about a new version from a daily background check ([e51cfbf](https://github.com/pi0trdotsys/Chrapak/commit/e51cfbf60f6d7edea3996ac6e98b09829f485047))


### Bug Fixes

* change the widget's language also when the app is not running ([4f9f793](https://github.com/pi0trdotsys/Chrapak/commit/4f9f7937a4cbcf9099219e15e2ed7cab07c07355))
* **deps:** bump zod to 4.6.x (GHSA-mrhx-c7xc-m3w5) ([#20](https://github.com/pi0trdotsys/Chrapak/issues/20)) ([954b6a5](https://github.com/pi0trdotsys/Chrapak/commit/954b6a523e0e92dc211fa21734315f311ccbfb22))
* **detection:** cap loud-breathing audio while the night is still recording ([33af033](https://github.com/pi0trdotsys/Chrapak/commit/33af0335c75f35d1bccd8dec867f97212349ac2e))
* **detection:** count snoring only when it beats breathing ([e40fdf4](https://github.com/pi0trdotsys/Chrapak/commit/e40fdf4e4ad771e8d53613917da58d615fb7dc8f))
* **detection:** decide from enough windows, and do not drop a minute for a glance ([a64abf1](https://github.com/pi0trdotsys/Chrapak/commit/a64abf12b6b45a6fef5b4fcf00e211fea25384ce))
* **detection:** judge a continuous stretch as a whole; deliver the unlock banner ([60cb7f8](https://github.com/pi0trdotsys/Chrapak/commit/60cb7f80ab14ea8bcb3487aaf4434cf7e57fe41d))
* **detection:** judge interrupted nights too and keep labelled episodes ([1b21c32](https://github.com/pi0trdotsys/Chrapak/commit/1b21c320c573a2fcfe305dee2a4605f17e5a6895))
* **notifications:** say why listening is not running, and only when it is not ([5fb2c50](https://github.com/pi0trdotsys/Chrapak/commit/5fb2c5073dec24696615b2e0ec93a1da8f6c8138))
* **notifications:** the charger alert really repeats until the window starts ([17fb96f](https://github.com/pi0trdotsys/Chrapak/commit/17fb96f6f08b62124aec75472d3804e13a3559e6))
* **report:** count snoring stretches, not 60 s pieces; record why listening ended ([0756610](https://github.com/pi0trdotsys/Chrapak/commit/07566100aa90ce53dff1888f35780f6dd9eaa741))
* **updates:** never install over a recording that has just started ([993c739](https://github.com/pi0trdotsys/Chrapak/commit/993c739f7635755fe633ec93493d2965c84db701))
* write the frequency band with a decimal point in English ([9df1e90](https://github.com/pi0trdotsys/Chrapak/commit/9df1e903178d01bc637acbdc1b825e4cf7293afe))
