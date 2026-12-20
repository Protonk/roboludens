import unittest

from experiments.ring.player import Player, Readout, SIZE, bit, dot, hear, tick, trace


class Ring(unittest.TestCase):
    def test_parallel_vote_for_every_input_and_state(self):
        for state in range(256):
            for byte in range(256):
                expected = 0
                for i in range(8):
                    vote = bit(state, (i-1) % 8) + bit(byte, i) + bit(byte, (i+1) % 8)
                    if vote > 0:
                        expected |= 1 << i
                self.assertEqual(tick(state, byte), expected)

    def test_direction_and_utf8(self):
        self.assertEqual(list(trace("of their")), [256, 16, 4, 2, 2, 1, 1, 1, 1])
        self.assertEqual(list(trace("in")), [256, 64, 8])
        self.assertEqual(list(trace("ni")), [256, 16, 4])
        self.assertEqual(list(trace("d’")), [256, 16, 1])
        self.assertEqual(list(trace("d'")), [256, 16, 8])
        self.assertEqual(list(trace("U"*8)), [256]*9)
        self.assertEqual(hear(83, "U"*8), 83)

    def test_separate_memories_and_a_slow_vote(self):
        a, b = Player(), Player()
        turn = a.listen("U after", proposing=True)
        self.assertEqual(turn.forecast, 0)
        self.assertEqual(a.slow, -1)
        a.fast = 16
        a.observe(True)
        self.assertEqual((a.fast, a.slow), (16, 1))
        a.readout.learn(a.features(), 1)
        self.assertEqual(b, Player())
        self.assertEqual(a.listen("is", proposing=False).forecast, 0)

    def test_early_action_can_leave_the_tail_unheard(self):
        a, b = Player(), Player()
        x = a.listen("different", proposing=True)
        self.assertLess(x.heard, len("different"))
        self.assertEqual(b.listen("different"[:x.heard], proposing=True), x)
        self.assertEqual(a, b)
        self.assertEqual(Player().listen("different", proposing=True, wait=True).heard, 9)
        with self.assertRaises(ValueError):
            a.listen("", proposing=True)

    def test_recursive_fit_against_the_batch_normal_equations(self):
        reader = Readout()
        gram = [[int(i == j) for j in range(SIZE)] for i in range(SIZE)]
        rhs = [0]*SIZE
        for i in range(40):
            x = Player((73*i) % 256, (-1)**i).features()
            y = 1 if i % 3 else -1
            reader.learn(x, y)
            for j, v in enumerate(x):
                rhs[j] += v*y
                for k, w in enumerate(x):
                    gram[j][k] += v*w
            self.assertEqual(rhs, reader.rhs)
            self.assertGreater(reader.det, 0)
            for j, row in enumerate(reader.adj):
                for k, column in enumerate(gram):
                    self.assertEqual(dot(row, column), reader.det if j == k else 0)
        reader = Readout()
        reader.learn(x, 1)
        self.assertEqual(reader.predict(x), 1)
        reader.learn(x, -1)
        self.assertEqual(reader.predict(x), 0)
        reader.learn(x, -1)
        self.assertEqual(reader.predict(x), -1)
