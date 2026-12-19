import unittest

from experiments.press.walk import Walk
from instruments.observer import observe


PAGE = "They named Jeanne as the aggressor. They named Louise as the victim."
OTHER = "They named Louise as the aggressor. They named Jeanne as the victim."
ACCOUNTS = ("Jeanne frappe Louise.", "Louise frappe Jeanne.")


class Assault(unittest.TestCase):
    def test_original_press_cannot_distinguish_the_two_accounts(self):
        for source in ACCOUNTS:
            with self.subTest(source=source):
                page, counts = observe(Walk.open(PAGE, source), 65_536)
                self.assertEqual(counts["encounters"], 4_883)
                self.assertEqual(counts["questions"], 0)
                self.assertEqual(counts["exchanges"], 4_883)
                self.assertEqual(page.text(), OTHER)
