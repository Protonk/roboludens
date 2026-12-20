"""Two trips from French back to French. The audience never sees the row number."""
from collections import Counter
from dataclasses import dataclass

from experiments.press.anneal import Page
from experiments.press.questions import nominations, questions
from experiments.press.quotations import MissingQuotation, current, draw, hear, publish, record_turn, settle
from experiments.press.relay import DIRECT, RETRACE, VIA_ENGLISH, VIA_GERMAN, load_relay
from instruments.returns import Record, common_actions, partition


def copy_page(page):
    return Page([line.copy() for line in page.lines], page.marks.copy(), page.bits.copy(),
                page.beat, page.cursor)


def opening(before, quotations):
    """The private dealer can nominate any row. The live play uses the tape."""
    cuts = nominations(before, quotations)
    held = copy_page(before)
    faces, live = draw(held, len(cuts))
    pages, receipts = [], []
    for i in range(len(cuts)):
        page = copy_page(held)
        receipt = settle(page, cuts, (faces, i))
        pages.append(page)
        receipts.append(receipt)
    return pages, receipts, live


@dataclass(frozen=True)
class Return:
    """Every reachable setting at the same French corner."""
    pages: dict
    record: Record
    route: str
    french: str

    @classmethod
    def carry(cls, pages, record, route, relay):
        if route not in (VIA_GERMAN, VIA_ENGLISH):
            raise ValueError("Visit both other languages and come back to French.")
        held = {i: copy_page(pages[i]) for i in record.rows}
        if len({(p.beat, p.cursor) for p in held.values()}) != 1:
            raise ValueError("The clock must agree on all surviving rows.")
        # One decision per delivered leg. The fourth leg is the English
        # rendering used to read the French arrival, outside the lap.
        packet = "fr"
        for language in route.split("-")[1:-1]:
            packet += "-" + language
            arrival = relay[packet]
            if not arrival.strip():
                raise ValueError("No manuscript arrived.")
            for page in held.values():
                page.advance()
            if language == "fr":
                return cls(held, record, route, arrival)
        raise ValueError("The lap never returned.")

    def visit(self, row, steps=0):
        """Move through the possible histories without spending a clock decision."""
        return copy_page(self.pages[self.record.shift(row, steps)])

    def ask(self, row, pair):
        page = self.visit(row)
        before = page.lines
        try:
            receipt = hear(page, *pair)
        except MissingQuotation:
            return None
        reply = (receipt["choices"], before != page.lines)
        return reply, page, receipt

    def table(self, menu):
        """The observer can replay every possible input without knowing which occurred."""
        def answer(i, pair):
            trial = self.ask(i, pair)
            return trial[0] if trial else None
        return [{i: answer(i, pair) for i in self.record.rows} for pair in menu]


def choose(record, table):
    """Choose from the public record. The actual row is unavailable here."""
    def common(test):
        return sorted(common_actions([{q for q, column in enumerate(table) if test(column[i])}
                                      for i in record.rows]))

    present = common(lambda r: r is not None)
    appointment = common(lambda r: r is not None and r[0] > 0)
    motion = common(lambda r: r is not None and r[1])
    distinct = [len(record.answers(column)) for column in table]
    if not present:
        raise MissingQuotation("No pair can be submitted on every remaining history.")
    # An appointment suffices. The players may still decline it.
    q = max(appointment or present, key=distinct.__getitem__)
    return dict(chosen=q, N=len(record.rows), D=distinct, present=present,
                appointment=appointment, motion=motion, bits=record.handoff_bits(table))


def deliver(corner, menu):
    """Fix the question before looking up the actual acknowledgement."""
    table = corner.table(menu)
    report = choose(corner.record, table)
    q = report["chosen"]
    return menu[q], table[q], report


def compare(corner, baseline, pair, replies):
    try:
        other, column, _ = deliver(corner, baseline)
    except MissingQuotation:
        return None
    return dict(same_question=pair == other,
                different_replies=sum(replies[i] != column[i] for i in corner.record.rows))


def play(before, balance, quotations, relay, *, reverse=False):
    """Spend three credits on copies. Only publish commits them to the ledger."""
    if balance < 3:
        raise ValueError("A circuit takes three credits.")
    # The text before the private nomination is public. Fix every menu now.
    text = before.paper()[0]
    menus = {route: questions(text, relay[route])
             for route in (DIRECT, RETRACE, VIA_GERMAN, VIA_ENGLISH)}
    pages, receipts, live = opening(before, quotations)
    blocks = {n: partition(pages, n) for n in (3, 4, 5)}
    record = Record(tuple(next(group for group in blocks[3] if live in group)))
    data = record_turn(before, pages[live], balance, quotations, receipts[live])
    data["circuit"] = dict(rows=len(pages), surviving=record.rows,
                           actions=Counter(r["result"] for r in receipts),
                           classes={n: list(map(len, groups)) for n, groups in blocks.items()})
    turns = [data]
    routes = (VIA_GERMAN, VIA_ENGLISH)
    if reverse:
        routes = routes[::-1]
    first = None
    for route in routes:
        corner = Return.carry(pages, record, route, relay)
        pair, column, report = deliver(corner, menus[route])
        report["controls"] = {r: compare(corner, menus[r], pair, column)
                              for r in (DIRECT, RETRACE)}
        # The second question can be put to the first held position as well.
        if first is None:
            first = corner
        else:
            prior = first.table([pair])[0]
            report["at_first_return"] = dict(D=len(first.record.answers(prior)),
                                             answer=prior[live])
        answer, page, receipt = corner.ask(live, pair)
        survivors = record.receive(column, answer)
        report.update(route=route, tick=corner.pages[live].beat, done=page.beat,
                      menu=menus[route], answer=answer, surviving=survivors.rows)
        turn = record_turn(pages[live], page, balance-len(turns), pair, receipt)
        turn["circuit"] = report
        turns.append(turn)
        pages = {i: corner.ask(i, pair)[1] for i in survivors.rows}
        record = survivors
    return turns


def circuit(home, label, cover, first, second, compositor, *, reverse=False):
    before, balance = current(home, label, cover)
    relay = load_relay(home, label)
    turns = play(before, balance, [first, second], relay, reverse=reverse)
    return publish(home, label, cover, turns, compositor)
