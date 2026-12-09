"""Tests the release pipeline wiring and documentation."""

from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORKFLOW = (ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8")
PR_POLICY = (ROOT / ".github/workflows/pr-policy.yml").read_text(encoding="utf-8")
ANDROID = (ROOT / "androidApp/build.gradle.kts").read_text(encoding="utf-8")
DESKTOP = (ROOT / "desktopApp/build.gradle.kts").read_text(encoding="utf-8")
PLAN = (ROOT / "PLAN.md").read_text(encoding="utf-8")

SPEC = importlib.util.spec_from_file_location(
    "release_version",
    Path(__file__).with_name("release_version.py"),
)
release = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(release)


class WorkflowTest(unittest.TestCase):
    """The workflow carries the triggers, gates and versions of each channel."""

    def test_a_main_push_is_the_only_stable_trigger(self) -> None:
        self.assertIn("branches: [main]", WORKFLOW)
        self.assertIn("channel=stable", WORKFLOW)

    def test_schedule_and_dispatch_are_available(self) -> None:
        self.assertIn("schedule:", WORKFLOW)
        self.assertIn("workflow_dispatch:", WORKFLOW)

    def test_publish_only_runs_from_main(self) -> None:
        self.assertIn("if: github.ref == 'refs/heads/main'", WORKFLOW)

    def test_the_repository_token_is_read_only_outside_publish(self) -> None:
        self.assertIn("contents: read", WORKFLOW)
        self.assertIn("permissions:\n      contents: write", WORKFLOW)

    def test_build_jobs_check_out_the_derived_target(self) -> None:
        self.assertEqual(WORKFLOW.count("ref: ${{ needs.version.outputs.target }}"), 2)

    def test_a_duplicate_release_tree_is_rejected(self) -> None:
        self.assertIn('"$start" = "$end"', WORKFLOW)
        self.assertIn("already released", WORKFLOW)

    def test_stable_tags_exclude_nightlies(self) -> None:
        self.assertIn(r"grep -Ex 'v[0-9]+\.[0-9]+\.[0-9]+'", WORKFLOW)

    def test_the_tag_lookup_does_not_exit_early(self) -> None:
        self.assertIn("awk 'NR == 1' || true", WORKFLOW)

    def test_the_nightly_has_no_date_in_its_name(self) -> None:
        source = (ROOT / "tools/release_version.py").read_text(encoding="utf-8")
        self.assertIn('name = f"{name}-nightly"', source)

    def test_the_nightly_replaces_the_previous_release(self) -> None:
        self.assertIn("gh release list --limit 100", WORKFLOW)
        self.assertIn('endswith("-nightly")', WORKFLOW)
        self.assertIn('gh release delete "$old_tag" --yes --cleanup-tag', WORKFLOW)
        self.assertIn('gh release delete "$TAG" --yes --cleanup-tag', WORKFLOW)

    def test_the_channels_mark_prerelease_and_latest(self) -> None:
        self.assertIn("--prerelease", WORKFLOW)
        self.assertIn("--latest", WORKFLOW)


class ArtifactTest(unittest.TestCase):
    """The artifacts carry the computed version."""

    def test_the_apk_is_built_and_checked_with_the_computed_version(self) -> None:
        self.assertIn('-ProtablockVersion="$VERSION"', WORKFLOW)
        self.assertIn('-ProtablockVersionCode="$VERSION_CODE"', WORKFLOW)
        self.assertIn("versionCode='$VERSION_CODE'", WORKFLOW)
        self.assertIn("versionName='$VERSION'", WORKFLOW)

    def test_the_android_defaults_stay_unchanged(self) -> None:
        self.assertIn('getOrElse("1").toInt()', ANDROID)
        self.assertIn('getOrElse("0.1.0")', ANDROID)

    def test_the_desktop_image_has_a_stable_name(self) -> None:
        self.assertIn('packageName = "RotaBlock"', DESKTOP)


class VersionBoundaryTest(unittest.TestCase):
    """Every conventional type carries the breaking bump; the code bounds hold."""

    def test_every_type_with_a_breaking_marker_bumps_the_major(self) -> None:
        for kind in ("feat", "fix", "perf", "refactor", "build", "ci", "docs", "test", "chore", "revert"):
            self.assertEqual(
                release.release_level([f"{kind}!: change the surface"]),
                release.MAJOR,
            )

    def test_minor_over_999_is_rejected(self) -> None:
        with self.assertRaises(ValueError):
            release.version_code(release.parse_base("0.1000.0"), "stable", None)

    def test_nightly_name_has_no_date_and_the_code_keeps_it(self) -> None:
        result = release.derive(["docs: add the images"], "0.1.0", "nightly", "20261209")
        self.assertEqual(result["version"], "0.1.1-nightly")
        self.assertNotIn("20261209", result["version"])
        self.assertEqual(result["version_code"], 20_261_209)


class ReleaseBranchTest(unittest.TestCase):
    """Releases reach main through a release branch cut from main."""

    def test_only_release_branches_may_target_main(self) -> None:
        self.assertIn("Only release branches may target main.", PR_POLICY)
        self.assertIn(r"^release/[a-z0-9._-]+$", PR_POLICY)

    def test_a_release_branch_never_targets_dev(self) -> None:
        self.assertIn(
            "pattern='^(feat|fix|ci|docs|refactor|test|chore|perf|build|revert)/[a-z0-9._-]+$'",
            PR_POLICY,
        )

    def test_the_stable_version_reads_dev_commits(self) -> None:
        self.assertIn("git fetch origin dev", WORKFLOW)
        self.assertIn("end=$(git log --format='%H %T' origin/dev", WORKFLOW)

    def test_the_plan_records_the_snapshot_release(self) -> None:
        self.assertIn("| `D-31` |", PLAN)
        self.assertIn("release branch", PLAN)


class DocumentationTest(unittest.TestCase):
    """The decision and the release process live in the plan."""

    def test_the_plan_records_the_release_decision_and_process(self) -> None:
        self.assertIn("### 13.10 Releases", PLAN)
        self.assertIn("| `D-30` |", PLAN)
        self.assertIn("previous nightly", PLAN)

    def test_the_plan_policy_job_runs_the_tools_tests(self) -> None:
        self.assertIn("python3 -m unittest discover -s tools -p 'test_*.py'", PR_POLICY)


if __name__ == "__main__":
    unittest.main()
