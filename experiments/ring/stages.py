"""A split lends type. A gang can return it and leave an appointment."""
from copy import deepcopy
from dataclasses import asdict, dataclass
from typing import Optional

from experiments.press.match import WORD, paragraphs
from experiments.ring.exchange import carry_signs, destination, exchange
from experiments.ring.letters import LETTERS, Parcel, Passage, partner, render
from experiments.ring.player import SIZE, hear, sign
from experiments.ring.triangle import prepare


@dataclass
class Loan:
    pair: Parcel
    origin: int
    features: Optional[list]
    reply: int
    exposed: int = 0


@dataclass
class Hand:
    seat: int
    pair: Optional[Parcel] = None
    book: Optional[int] = None
    paragraph: Optional[int] = None
    until: Optional[int] = None  # A matched hold ends at this absolute beat.


def pages(books, n):
    return [WORD.findall(book[n]) for book in books]


def ending(text, place, size):
    """Ask for two letters at the corresponding point in another paragraph."""
    words = [w for w in LETTERS.findall(text) if len(w) >= 2]
    return words[place*len(words)//size][-2:] if words else None


def answer(giver, receiver, window, proposal, features, beat, echo):
    """On a split the last two places of the two windows are the very same type."""
    arrivals = []
    heard = proposal.heard

    def through(length):
        nonlocal heard
        while heard < length:
            letter = window[heard]
            giver.fast = hear(giver.fast, letter)
            arrivals.append(dict(beat=beat, letter=letter, offset=heard-1))
            heard += 1

    def reading():
        for previous, character in enumerate(window):
            # Asking for the next character lets the previous one through.
            through(previous)
            yield character

    live = echo and echo != "reply-first"
    reply = receiver.listen(reading() if live else window, proposing=False)
    if features is not None:
        giver.readout.learn(features, sign(reply.yes))
    if echo == "reply-last":
        through(reply.heard)
    giver.observe(reply.yes)
    if echo:
        arrivals.append(dict(beat=beat, reply=reply.yes))
        through(reply.heard)
    return reply, arrivals


class Stages:
    def __init__(self, french, english, *, tape=None):
        self.source = paragraphs(french)
        self.french = self.source.copy()
        self.books = [paragraphs(text) for text in english]
        size = len(self.source)
        if not size or len(self.books) != 3 or any(len(b) != size for b in self.books):
            raise ValueError("Supply French and three books with corresponding paragraphs.")
        if any(not WORD.search(p) for book in self.books for p in book):
            raise ValueError("Each English paragraph needs a word.")
        if tape is not None and (not isinstance(tape, str) or not tape or set(tape)-set("HT")):
            raise ValueError("A replacement clock needs a strip of H and T.")
        self.tape = tape
        self.clock = Passage()
        self.loans = [None]*size
        self.next = [None]*size
        self.hand = None
        self.bookmarks = None
        self.number = 0

    def texts(self):
        return ["\n\n".join(book) for book in self.books]

    def record(self):
        position = dict(number=self.number, tape=self.tape, source=self.source.copy(), french=self.french.copy(),
                        books=deepcopy(self.books), clock=self.clock.record(), next=deepcopy(self.next),
                        loans=[asdict(item) if item else None for item in self.loans],
                        hand=asdict(self.hand) if self.hand else None)
        if self.bookmarks is not None:
            position["bookmarks"] = deepcopy(self.bookmarks)
        return position

    @classmethod
    def resume(cls, saved):
        game = cls("\n\n".join(saved["source"]), ["\n\n".join(b) for b in saved["books"]],
                   tape=saved["tape"])
        game.number = saved["number"]
        game.french = saved["french"].copy()
        game.clock = Passage.resume(saved["clock"])
        game.next = deepcopy(saved["next"])
        if "bookmarks" in saved:
            game.bookmarks = deepcopy(saved["bookmarks"])
            if len(game.bookmarks) != len(game.source):
                raise ValueError("Keep one bookmark per paragraph.")
            for n, (book, k) in enumerate(game.bookmarks):
                if book not in range(3) or k not in range(len(WORD.findall(game.books[book][n]))):
                    raise ValueError("The bookmark is outside the book.")
        game.loans = [Loan(**dict(item, pair=Parcel(**item["pair"]))) if item else None
                      for item in deepcopy(saved["loans"])]
        outstanding = set()
        if saved["hand"]:
            game.hand = Hand(**saved["hand"])
            hand = game.hand
            if hand.seat not in (0, 1) or (hand.until is not None and hand.until <= game.clock.beat):
                raise ValueError("Invalid hold.")
            if hand.pair:
                pair = hand.pair = Parcel(**hand.pair)
                if (hand.until is not None or pair.deliveries != 1 or pair.giver == hand.seat
                        or hand.book not in range(3) or hand.paragraph not in range(len(game.books[0]))):
                    raise ValueError("Invalid intervention.")
                words = WORD.findall(game.books[hand.book][hand.paragraph])
                deepcopy(pair).give(words, pair.place, pair.giver)
                outstanding.add(pair.number)
        if any(len(items) != len(game.source) for items in (game.french, game.next, game.loans)):
            raise ValueError("Lost a paragraph at the handover.")
        for n, loan in enumerate(game.loans):
            if loan:
                if game.next[n] or loan.pair.number in outstanding:
                    raise ValueError("Two claims on the same delivery.")
                game.check(n, loan)
                outstanding.add(loan.pair.number)
            elif game.french[n] != game.source[n]:
                raise ValueError("An unaccounted change to the French.")
            elif game.next[n]:
                i, seat = game.next[n]
                words = LETTERS.findall(game.source[n])
                if seat not in (0, 1) or i not in range(len(words)) or len(words[i]) < 3:
                    raise ValueError("Invalid appointment.")
        if game.clock.travelling or game.clock.parcel or max(outstanding, default=0) > game.clock.issued:
            raise ValueError("The clock disagrees with the outstanding deliveries.")
        return game

    def check(self, n, loan):
        """The dealer alone has the intact paragraph. Account for the actual pair."""
        words = LETTERS.findall(self.french[n])
        pair = deepcopy(loan.pair)
        if pair.deliveries != 1 or pair.place == loan.origin or loan.exposed not in (0, 1):
            raise ValueError("Expected an outstanding first delivery.")
        if loan.reply not in (-1, 1) or (loan.features is not None and (
                len(loan.features) != SIZE or set(loan.features)-{-1, 1} or loan.features[-1] != 1)):
            raise ValueError("Invalid fit receipt.")
        pair.give(words, pair.place, pair.giver)
        pair.receive(words, loan.origin, 1-pair.giver)
        if render(words, LETTERS.split(self.french[n])) != self.source[n]:
            raise ValueError("The loan does not account for this paragraph.")

    def insert(self, seat, letters, book, paragraph, place):
        """A visitor lends two new letters through one player's outgoing hand."""
        if seat not in (0, 1) or book not in range(3) or paragraph not in range(len(self.source)):
            raise ValueError("Choose a hand, manuscript and paragraph.")
        text = self.books[book][paragraph]
        words = WORD.findall(text)
        pair = Parcel(self.clock.issued+1, letters, seat, -1)
        pair.receive(words, place, 1-seat)
        self.clock.issued = pair.number
        self.hand = Hand(seat, pair, book, paragraph)
        self.books[book][paragraph] = render(words, WORD.split(text))
        heard = self.clock.players[1-seat].listen(words[place][-3:], proposing=False)
        return dict(action="insert", beat=self.clock.beat, hand=asdict(self.hand),
                    word=words[place], signal=asdict(heard))

    def tick(self):
        self.clock.tick(self.tape)
        if self.hand and self.hand.until == self.clock.beat:
            self.hand = None

    def rotate(self, n, i, proposal, reply, old_signs=None):
        """Move three equal lengths of type. The answers set direction and approach."""
        hand = self.hand
        sending = hand and hand.pair and proposal.yes
        direction = sign(proposal.yes)
        if sending:
            # The only player free to offer is the one who took these letters.
            text = self.books[hand.book][hand.paragraph]
            old = WORD.findall(text)
            hand.pair.give(old, hand.pair.place, 1-hand.seat)
            self.books[hand.book][hand.paragraph] = render(old, WORD.split(text))

        rows = pages(self.books, n)
        width = min(proposal.heard+reply.heard, *map(len, rows))
        starts = []
        for row in rows:
            offset = (self.clock.cursor+i) % (len(row)-width+1)
            starts.append(offset if reply.yes else len(row)-width-offset)
        strips = [row[k:k+width] for row, k in zip(rows, starts)]
        move = dict(starts=starts, width=width, direction=direction)
        if old_signs is not None:
            move["carried"] = carry_signs(strips, self.clock.cursor, old_signs, self.clock.players)
        for b, (row, k) in enumerate(zip(rows, starts)):
            row[k:k+width] = strips[(b-direction) % 3]
        if sending:
            b = (hand.book+direction) % 3
            hand.pair.receive(rows[b], starts[b], hand.seat)
            move["released"] = dict(beat=self.clock.beat, book=b, pair=asdict(hand.pair))
            self.hand = None
        elif hand and hand.pair and hand.paragraph == n:
            # A strip can carry the marked word while the recipient still holds it.
            hand.book, hand.pair.place = destination(move, hand.book, hand.pair.place)
        for row, book in zip(rows, self.books):
            book[n] = render(row, WORD.split(book[n]))
        return move

    def split(self, n, follow, learn, visit=None, carry=False, echo=False):
        self.tick()
        appointment = self.next[n]
        seat = appointment[1] if appointment else n % 2
        words = LETTERS.findall(self.french[n])
        sites = [i for i, w in enumerate(words) if len(w) >= 5]
        reason = None
        if self.loans[n]:
            reason = "outstanding"
        elif self.hand and self.hand.seat == seat:
            reason = "occupied"
        elif sum(len(w) >= 3 for w in words) < 2 or (not sites and not (follow and appointment)):
            reason = "no site"
        if reason:
            self.tick()
            return dict(action=reason, seat=seat)

        i = appointment[0] if follow and appointment else sites[self.clock.cursor % len(sites)]
        self.next[n] = None
        present = visit is not None and visit.place is not None
        if present:
            visit.open(self, seat)
        old = [p.slow for p in self.clock.players] if carry else None
        a, b = self.clock.players[seat], self.clock.players[1-seat]
        self.clock.issued += 1
        pair = Parcel(self.clock.issued, words[i][-2:], seat, i)
        proposal = a.listen(visit.offer if present else words[i][-3:], proposing=True)
        x = list(a.features()) if learn else None
        word = words[i]
        pair.give(words, i, seat)
        j = partner(words, i, 1 if seat == 0 else -1)
        self.tick()
        b.observe(proposal.yes)
        pair.receive(words, j, 1-seat)
        reply, arrivals = answer(a, b, visit.answer if present else words[j][-3:],
                                 proposal, x, self.clock.beat, echo)
        self.loans[n] = Loan(pair, i, x, sign(reply.yes))
        self.french[n] = render(words, LETTERS.split(self.french[n]))
        move = self.rotate(n, i, proposal, reply, old)
        event = dict(action="lend", seat=seat, word=word, received=words[j], loan=asdict(self.loans[n]),
                     proposal=asdict(proposal), reply=asdict(reply), move=move)
        if echo:
            event["arrivals"] = arrivals
        if visit is not None:
            event["witness"] = visit.finish(self, move)
        return event

    def walk(self, n, rows):
        """Visit each address once, by columns, even when recognition fails."""
        if self.bookmarks is None:
            self.bookmarks = [[0, 0] for _ in self.source]
        book, k = self.bookmarks[n]
        b, i = book, k
        while True:
            b = (b+1) % 3
            if b == 0:
                i = (i+1) % max(map(len, rows))
            if i < len(rows[b]):
                self.bookmarks[n] = [b, i]
                return book, k

    def take_order(self, n, seat, book, words, k, order):
        """The giver losing a fitted answer takes one bit of English word order."""
        player = self.clock.players[seat]
        old = player.slow
        other = (k+1) % len(words)
        before = [words[k], words[other]]
        player.slow, changed = exchange(words, k, other, old)
        passed = changed and order in ("turn", "walk")
        if changed:
            page = self.books[book]
            page[n] = render(words, WORD.split(page[n]))
            hand = self.hand
            if hand and hand.pair and (hand.book, hand.paragraph) == (book, n):
                if hand.pair.place == k:
                    hand.pair.place = other
                elif hand.pair.place == other:
                    hand.pair.place = k
        if passed:
            self.next[n][1] = seat
        return dict(beat=self.clock.beat, seat=seat, book=book, place=k, words=before,
                    old=old, new=player.slow, changed=changed, passed=passed)

    def gang(self, n, witnesses, target, forget, order=None):
        loan = self.loans[n]
        if not loan:
            return dict(action="clear")
        self.check(n, loan)
        pair, i = loan.pair, loan.origin
        source = LETTERS.findall(self.source[n])
        question = source[i][-2:] if target is None else ending(target[n], i, len(source))
        rows = pages(self.books, n)
        hits = []
        distance = max((len(rows[b]) for b in witnesses), default=0)
        for k in range(distance):
            self.tick()
            hits = [b for b in witnesses if k < len(rows[b]) and rows[b][k][-2:] == question]
            if hits:
                break
        event = dict(number=pair.number, question=question, hits=hits, exposed=None)
        if not hits:
            self.tick()
            event["exposed"] = source[i][-2+loan.exposed]
            loan.exposed += 1
            if loan.exposed < 2:
                return dict(event, action="wait")

        words = LETTERS.findall(self.french[n])
        j, holder = pair.place, pair.giver
        pair.give(words, j, holder)
        pair.receive(words, i, 1-holder)
        self.french[n] = render(words, LETTERS.split(self.french[n]))
        self.next[n] = [j, holder]
        forgotten = forget and loan.features is not None
        if forgotten:
            self.clock.players[pair.giver].readout.forget(loan.features, loan.reply)
            if order == "walk":
                book, k = self.walk(n, rows)
                event["order"] = self.take_order(n, pair.giver, book, rows[book], k, order)
            elif order and hits:
                book = hits[self.clock.cursor % len(hits)]
                event["order"] = self.take_order(n, pair.giver, book, rows[book], k, order)
        self.loans[n] = None
        return dict(event, action="return", pair=asdict(pair), forgotten=forgotten,
                    appointment=self.next[n].copy(), word=words[j])

    def advance(self, phase, *, forget=True, witnesses=(0, 1, 2), skip_fit=(), skip_appointment=(),
                target=None, insert=None, hold=None, table=None, mode=None, only=None,
                carry=False, order=None, echo=False, alter_echo=()):
        """One stage. Optional supplies belong to this entrance only."""
        if phase not in ("split", "gang", "triangle") or any(b not in range(3) for b in witnesses):
            raise ValueError("Name a stage and existing witnesses.")
        if order not in (None, "sign", "turn", "walk") or (order and phase != "gang"):
            raise ValueError("Use sign, turn or walk on a gang.")
        if carry and phase == "gang":
            raise ValueError("A split or a triangle can carry signs.")
        changes = dict(alter_echo)
        if (not isinstance(echo, bool) or (echo and phase != "split") or (changes and not echo)
                or len(changes) != len(alter_echo)
                or any(v not in ("mute", "reply-first", "reply-last") for v in changes.values())):
            raise ValueError("Use echo on a split. Change each hearing at most once.")
        if phase == "triangle":
            if table is None or insert or hold or self.hand or skip_appointment:
                raise ValueError("The triangle needs a table, its appointments and two free hands.")
            visits = prepare(self, table, mode, only)
        elif any(x is not None for x in (table, mode, only)):
            raise ValueError("Use a triangle stage to supply a table.")
        if any(n not in range(len(self.source)) for n in (*skip_fit, *skip_appointment, *changes)):
            raise ValueError("Choose an existing paragraph.")
        if target is not None:
            target = paragraphs(target)
            if phase != "gang" or len(target) != len(self.source):
                raise ValueError("A target belongs to one gang and needs matching paragraphs.")
        if (insert and hold) or ((insert or hold) and self.hand):
            raise ValueError("Only one intervention at a time.")
        events = []
        if insert:
            events.append(self.insert(**insert))
        if hold:
            seat, until = hold
            if seat not in (0, 1) or (until is not None and until <= self.clock.beat):
                raise ValueError("A hold needs a hand and a future release.")
            self.hand = Hand(seat, until=until)
            events.append(dict(action="hold", beat=self.clock.beat, hand=asdict(self.hand)))
        for n in range(len(self.source)):
            start = self.clock.beat
            if phase == "gang":
                event = self.gang(n, witnesses, target, forget, order)
            else:
                visit = visits[n] if phase == "triangle" else None
                hearing = changes.get(n, echo)
                event = self.split(n, n not in skip_appointment, n not in skip_fit, visit, carry,
                                   False if hearing == "mute" else hearing)
            events.append(dict(event, paragraph=n, start=start, beat=self.clock.beat))
        self.number += 1
        return events
