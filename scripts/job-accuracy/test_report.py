import unittest

from report import interval, report
from sample import LABELS, to_row


def row(**answers):
    return {label: "" for label in LABELS} | answers


class ReportTest(unittest.TestCase):
    def test_only_labeled_rows_count(self):
        lines = report([row(software="yes"), row(software="No"), row()])
        self.assertIn("software: 1 of 2 correct (50%", lines[1])
        self.assertIn("1 unlabeled", lines[1])
        self.assertEqual("early_career: no labels yet", lines[0])

    def test_unclear_answers_are_refused(self):
        with self.assertRaises(SystemExit):
            report([row(software="maybe")])

    def test_a_perfect_sample_still_has_a_range(self):
        low, high = interval(200, 200)
        self.assertLess(low, 1)
        self.assertAlmostEqual(1, high)

    def test_formulas_in_titles_are_kept_as_text(self):
        job = {"jobId": "1", "company": "Acme", "title": "=HYPERLINK(1)", "location": "", "applyUrl": ""}
        self.assertEqual("'=HYPERLINK(1)", to_row("internships", job)["title"])


if __name__ == "__main__":
    unittest.main()
