"""Exchange a slow sign for word order. A strip can also travel backwards."""


def exchange(words, left, right, slow):
    """Read the order and leave the old sign there. Equal words cannot take a sign."""
    a, b = words[left], words[right]
    if a == b:
        return slow, False
    incoming = 1 if a < b else -1
    if incoming != slow:
        words[left], words[right] = b, a
    return incoming, incoming != slow


def carry_signs(strips, cursor, old, players):
    """A changed cell sends a strip in its old direction, relative to departure."""
    receipts = []
    for seat, (sign, player) in enumerate(zip(old, players)):
        if sign == player.slow:
            continue
        book = (cursor+seat) % len(strips)
        strip = strips[book]
        if sign < 0:
            strip.reverse()
        receipts.append(dict(seat=seat, book=book, old=sign, new=player.slow,
                             reversed=sign < 0, distinct=strip != strip[::-1]))
    return receipts


def destination(move, book, place):
    """The landing address of a particular word, including a possible reversal."""
    offset = place-move["starts"][book]
    if not 0 <= offset < move["width"]:
        return book, place
    if any(r["book"] == book and r["reversed"] for r in move.get("carried", ())):
        offset = move["width"]-1-offset
    book = (book+move["direction"]) % len(move["starts"])
    return book, move["starts"][book]+offset
