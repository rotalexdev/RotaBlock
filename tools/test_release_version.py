"""Tests the release version derivation."""

from __future__ import annotations

import importlib.util
import io
import json
import unittest
from pathlib import Path

SPEC = importlib.util.spec_from_file_location(
    "release_version",
    Path(__file__).with_name("release_version.py"),
)
release = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(release)


class BaseTest(unittest.TestCase):
    """A base version is a semantic triple, optionally tagged."""

    def test_plain_version_parses(self) -> None:
        self.assertEqual(release.parse_base("1.2.3"), (1, 2, 3))

    def test_tagged_version_parses(self) -> None:
        self.assertEqual(release.parse_base("v0.1.0"), (0, 1, 0))

    def test_incomplete_version_is_rejected(self) -> None:
        with self.assertRaises(ValueError):
            release.parse_base("1.2")


class LevelTest(unittest.TestCase):
    """The commit subjects decide the bump."""

    def test_feature_bumps_the_minor(self) -> None:
        self.assertEqual(release.release_level(["feat: add a mode"]), release.MINOR)

    def test_scoped_feature_bumps_the_minor(self) -> None:
        self.assertEqual(release.release_level(["feat(ui): add a mode"]), release.MINOR)

    def test_fix_bumps_the_patch(self) -> None:
        self.assertEqual(release.release_level(["fix: keep the focus"]), release.PATCH)

    def test_every_conventional_type_bumps_the_patch(self) -> None:
        for kind in ("perf", "refactor", "build", "ci", "docs", "test", "chore", "revert"):
            self.assertEqual(release.release_level([f"{kind}: change the build"]), release.PATCH)

    def test_breaking_marker_bumps_the_major(self) -> None:
        self.assertEqual(release.release_level(["feat!: replace the store"]), release.MAJOR)

    def test_scoped_breaking_marker_bumps_the_major(self) -> None:
        self.assertEqual(release.release_level(["fix(engine)!: replace the store"]), release.MAJOR)

    def test_breaking_wins_over_a_later_feature(self) -> None:
        subjects = ["feat: add a mode", "fix!: replace the store", "feat: add another mode"]
        self.assertEqual(release.release_level(subjects), release.MAJOR)

    def test_unrecognized_subject_is_ignored(self) -> None:
        self.assertEqual(release.release_level(["Update the readme"]), release.PATCH)

    def test_no_subject_bumps_the_patch(self) -> None:
        self.assertEqual(release.release_level([]), release.PATCH)


class BumpTest(unittest.TestCase):
    """One bump moves exactly the component it names."""

    def test_major_bump_clears_the_rest(self) -> None:
        self.assertEqual(release.bump((1, 2, 3), release.MAJOR), (2, 0, 0))

    def test_minor_bump_clears_the_patch(self) -> None:
        self.assertEqual(release.bump((1, 2, 3), release.MINOR), (1, 3, 0))

    def test_patch_bump_keeps_the_rest(self) -> None:
        self.assertEqual(release.bump((1, 2, 3), release.PATCH), (1, 2, 4))


class DeriveTest(unittest.TestCase):
    """A release carries a name and an installable Android version code."""

    def test_stable_documentation_release_bumps_the_patch(self) -> None:
        result = release.derive(["docs: add the images"], "v0.1.0", "stable", None)
        self.assertEqual(result["version"], "0.1.1")
        self.assertEqual(result["version_code"], 1001)
        self.assertEqual(result["channel"], "stable")

    def test_stable_feature_release_bumps_the_minor(self) -> None:
        result = release.derive(["feat: add a mode"], "0.1.0", "stable", None)
        self.assertEqual(result["version"], "0.2.0")
        self.assertEqual(result["version_code"], 2000)

    def test_stable_breaking_release_bumps_the_major(self) -> None:
        result = release.derive(["feat!: replace the store"], "1.2.3", "stable", None)
        self.assertEqual(result["version"], "2.0.0")
        self.assertEqual(result["version_code"], 2_000_000)

    def test_nightly_carries_the_suffix(self) -> None:
        result = release.derive(["docs: add the images"], "0.1.0", "nightly", "20261209")
        self.assertEqual(result["version"], "0.1.1-nightly")

    def test_nightly_version_code_is_the_date(self) -> None:
        result = release.derive(["docs: add the images"], "0.1.0", "nightly", "20261209")
        self.assertEqual(result["version_code"], 20_261_209)

    def test_nightly_needs_a_date(self) -> None:
        with self.assertRaises(ValueError):
            release.derive([], "0.1.0", "nightly", None)

    def test_invalid_date_is_rejected(self) -> None:
        with self.assertRaises(ValueError):
            release.derive([], "0.1.0", "nightly", "20261332")

    def test_out_of_range_component_is_rejected(self) -> None:
        with self.assertRaises(ValueError):
            release.derive([], "0.1.1000", "stable", None)


class MainTest(unittest.TestCase):
    """The command reads subjects from stdin and reports the version."""

    def test_json_output(self) -> None:
        stdout = io.StringIO()
        code = release.main(
            ["release_version.py", "--base", "0.1.0"],
            stdin=io.StringIO("feat: add a mode\n"),
            stdout=stdout,
        )
        self.assertEqual(code, 0)
        self.assertEqual(
            json.loads(stdout.getvalue()),
            {"channel": "stable", "version": "0.2.0", "version_code": 2000},
        )

    def test_actions_output(self) -> None:
        stdout = io.StringIO()
        code = release.main(
            [
                "release_version.py",
                "--base",
                "0.1.0",
                "--channel",
                "nightly",
                "--date",
                "20261209",
                "--format",
                "actions",
            ],
            stdin=io.StringIO("fix: keep the focus\n"),
            stdout=stdout,
        )
        self.assertEqual(code, 0)
        self.assertEqual(
            stdout.getvalue().splitlines(),
            [
                "version=0.1.1-nightly",
                "version_code=20261209",
                "channel=nightly",
            ],
        )

    def test_invalid_base_fails(self) -> None:
        stderr = io.StringIO()
        code = release.main(
            ["release_version.py", "--base", "0.1"],
            stdin=io.StringIO(""),
            stdout=io.StringIO(),
            stderr=stderr,
        )
        self.assertEqual(code, 1)
        self.assertIn("invalid base version", stderr.getvalue())


if __name__ == "__main__":
    unittest.main()
