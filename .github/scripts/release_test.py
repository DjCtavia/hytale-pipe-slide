"""Run with: python -m unittest release_test, from this folder."""
import unittest

from release import Commit, next_version, notes, parse, previous_release


def commits(*subjects):
    return [parse(f"abc1234 {subject}") for subject in subjects]


class NextVersionTest(unittest.TestCase):

    def test_the_first_release_is_1_0_0(self):
        self.assertEqual((1, 0, 0), next_version(None, commits("fix: a"), is_major=False))
        self.assertEqual((1, 0, 0), next_version(None, commits("feat: a"), is_major=True))

    def test_many_features_count_once_and_reset_the_last_number(self):
        self.assertEqual((1, 3, 0), next_version((1, 2, 3), commits("feat: a", "fix: b", "feat: c"), is_major=False))

    def test_many_other_commits_count_once(self):
        version = next_version((1, 2, 3), commits("fix: a", "refactor: b", "docs: c"), is_major=False)

        self.assertEqual((1, 2, 4), version)

    def test_a_commit_without_a_type_counts_as_another_change(self):
        self.assertEqual((1, 2, 4), next_version((1, 2, 3), commits("Update the texture"), is_major=False))

    def test_no_commit_makes_no_release(self):
        self.assertIsNone(next_version((1, 2, 3), [], is_major=False))

    def test_a_major_release_needs_no_commit(self):
        self.assertEqual((2, 0, 0), next_version((1, 35, 8), [], is_major=True))
        self.assertEqual((4, 0, 0), next_version((3, 4, 13), commits("feat: a"), is_major=True))

    def test_a_commit_never_makes_a_major_release(self):
        self.assertEqual((1, 3, 0), next_version((1, 2, 3), commits("feat!: a"), is_major=False))


class PreviousReleaseTest(unittest.TestCase):

    def test_versions_are_compared_as_numbers(self):
        self.assertEqual((1, 10, 0), previous_release(["1.9.0", "1.10.0", "1.2.12"], is_major=False))

    def test_other_tags_are_ignored(self):
        self.assertIsNone(previous_release(["backup", "v2", "1.0"], is_major=False))

    def test_a_major_release_follows_the_one_before(self):
        self.assertEqual((2, 0, 0), previous_release(["1.0.0", "2.0.0", "2.4.1"], is_major=True))


class ParseTest(unittest.TestCase):

    def test_the_type_is_read_with_or_without_a_scope(self):
        self.assertEqual(Commit("abc1234", "feat", "add a pipe", None), parse("abc1234 feat: add a pipe"))
        self.assertEqual(Commit("abc1234", "fix", "stop here", None), parse("abc1234 Fix(slide): stop here"))

    def test_a_subject_without_a_type_is_kept_whole(self):
        self.assertEqual(Commit("abc1234", "", "Note: read me", None), parse("abc1234 Note: read me"))

    def test_the_pull_request_of_a_squash_is_read(self):
        self.assertEqual(Commit("abc1234", "feat", "add a pipe", "12"), parse("abc1234 feat: add a pipe (#12)"))
        self.assertEqual(Commit("abc1234", "", "Add a pipe", "12"), parse("abc1234 Add a pipe (#12)"))

    def test_the_pull_request_of_a_merge_is_given(self):
        self.assertEqual("7", parse("abc1234 fix: stop here", {"abc1234": "7"}).pull_request)


class NotesTest(unittest.TestCase):

    def test_changes_are_grouped_and_empty_groups_left_out(self):
        text = notes(commits("docs: a guide", "feat: a pipe", "feat: a slope"), "url")

        link = "([abc1234](url/commit/abc1234))"
        self.assertEqual(f"## New\n\n- A pipe {link}\n- A slope {link}\n\n## Other changes\n\n- A guide {link}\n", text)

    def test_a_change_links_to_its_pull_request_and_its_commit(self):
        text = notes([parse("abc1234567890 fix: stop here (#12)")], "url")

        self.assertIn("- Stop here ([#12](url/pull/12), [abc1234](url/commit/abc1234567890))\n", text)


if __name__ == "__main__":
    unittest.main()
