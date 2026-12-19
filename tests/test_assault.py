import unittest

from experiments.press.walk import Walk, index_names
from instruments import branch, dumps, loads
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

    def test_wrestler_takes_every_offer(self):
        for source in ACCOUNTS:
            game = Walk.open(PAGE, source, policy="wrestler")
            page, counts = observe(game, 65_536)
            self.assertEqual(counts["encounters"], counts["exchanges"])
            self.assertEqual(page.text(), OTHER)

    def test_order_can_veto_an_exchange_at_delivery(self):
        for source, expected in zip(ACCOUNTS, (PAGE, OTHER)):
            game = Walk.open(PAGE, source, policy="names")
            page, counts = observe(game, 65_536)
            self.assertGreater(counts["vetoes"], 0)
            self.assertEqual(page.text(), expected)
            game.play(65_536)
            self.assertEqual(page, game)
            self.assertEqual(page.names, source.rstrip(".").split()[::2])

    def test_passive_undoes_the_advantage(self):
        game = Walk.open(PAGE, "Louise est frappée par Jeanne.", policy="names")
        game.play(65_536)
        self.assertEqual(game.text(), OTHER)  # Wrong. Jeanne struck Louise.

    def test_index_and_cues_can_both_be_left_behind(self):
        game = Walk.open(PAGE, ACCOUNTS[1], policy="names")
        self.assertEqual(game, loads(dumps(game)))
        empty = branch(game, forget=["french"])
        self.assertEqual(empty, Walk.open(PAGE, policy="names"))
        edited = branch(game, text=PAGE + " Jeanne!")
        self.assertEqual(edited.names, ["Louise"])
        self.assertEqual(edited, loads(dumps(edited)))
        self.assertEqual(index_names(["Jo", "A", "a", "Z", "A"], "A Jo a Z Z"), ["Jo"])
