# -*- coding: utf-8 -*-
import hashlib
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from xml.etree import ElementTree as ET

import install_watch as installer


class WatchInstallerTests(unittest.TestCase):
    def test_rpk_manifest_is_read(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            rpk = Path(directory) / "app.rpk"
            with zipfile.ZipFile(rpk, "w") as archive:
                archive.writestr(
                    "manifest.json",
                    json.dumps(
                        {
                            "package": "com.opencapture.openpocketcine.watch",
                            "name": "OpenPocketCine 手表遥控",
                            "versionName": "0.4.9",
                        }
                    ),
                )
            self.assertEqual(
                installer.rpk_package(rpk),
                ("com.opencapture.openpocketcine.watch", "OpenPocketCine 手表遥控", "0.4.9"),
            )

    def test_sha256_sums_parser(self) -> None:
        digest = hashlib.sha256(b"rpk").hexdigest()
        with tempfile.TemporaryDirectory() as directory:
            sums = Path(directory) / "SHA256SUMS.txt"
            sums.write_text(f"{digest}  watch.rpk\n")
            self.assertEqual(installer.parse_sums(sums)["watch.rpk"], digest)

    def test_ui_bounds_center(self) -> None:
        node = ET.fromstring('<node text="install" bounds="[10,20][110,220]" />')
        self.assertEqual(installer.center(node), (60, 120))
        self.assertEqual(installer.node_text(node), "install")


if __name__ == "__main__":
    unittest.main()
