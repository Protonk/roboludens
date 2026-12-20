"""Set one reading copy from plain English. The compositor gets only the text."""

from io import BytesIO
from pathlib import Path

from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas

from experiments.catch.proof import TITLE

WIDTH, HEIGHT = 396, 612
MARGIN = 48
MEASURE = WIDTH - 2*MARGIN
SIZE, LEADING = 11.75, 16.25
INDENT = 14
ROMAN, ITALIC = "Book", "BookItalic"
UNKNOWN = "⁇"  # A literal SentencePiece reading.
SYMBOL = "BookSymbol"


def register():
    library = Path("/System/Library/Fonts/Supplemental")
    if (library / "Iowan Old Style.ttc").exists():
        faces = [TTFont(name, str(library / "Iowan Old Style.ttc"), subfontIndex=i)
                 for name, i in ((ROMAN, 0), (ITALIC, 2))]
    else:
        # The Vera family ships with ReportLab.
        faces = [TTFont(ROMAN, "Vera.ttf"), TTFont(ITALIC, "VeraIt.ttf")]
    for face in faces:
        pdfmetrics.registerFont(face)


def register_unknown():
    for name in ("/System/Library/Fonts/Apple Symbols.ttf",
                 "/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf",
                 "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if Path(name).exists():
            face = TTFont(SYMBOL, name)
            if ord(UNKNOWN) in face.face.charWidths:
                pdfmetrics.registerFont(face)
                return
    raise ValueError("A font with a double question mark is needed for this impression.")


def width(word):
    if UNKNOWN not in word:
        return pdfmetrics.stringWidth(word, ROMAN, SIZE)
    return sum(pdfmetrics.stringWidth(c, SYMBOL if c == UNKNOWN else ROMAN, SIZE) for c in word)


def lines(paragraph, indent):
    """Choose the breaks for the whole paragraph, allowing a little shrink."""
    words = paragraph.split()
    widths = [width(w) for w in words]
    space = pdfmetrics.stringWidth(" ", ROMAN, SIZE)
    n = len(words)
    costs = [float("inf")] * n + [0]
    breaks = {}
    for i in reversed(range(n)):
        limit = MEASURE - (indent if i == 0 else 0)
        ink = 0
        for j in range(i+1, n+1):
            ink += widths[j-1]
            gaps = j-i-1
            if ink + gaps*space*0.76 > limit:
                break
            if j == n and ink + gaps*space <= limit:
                penalty, extra = (8 if i and ink < MEASURE/6 else 0), 0
            elif gaps:
                extra = (limit-ink)/gaps - space
                penalty = (extra/space * (2 if extra < 0 else 1))**2
            else:
                penalty, extra = 100, 0
            if costs[j] + penalty < costs[i]:
                costs[i] = costs[j] + penalty
                breaks[i] = j, extra
    if 0 not in breaks:
        raise ValueError("An unbroken word exceeds the measure.")
    i = 0
    while i < n:
        j, extra = breaks[i]
        yield (indent if i == 0 else 0, " ".join(words[i:j]), extra)
        i = j


def opening(page):
    page.setFont(ROMAN, 24)
    page.drawCentredString(WIDTH/2, HEIGHT-85, TITLE)
    byline = "ROLAND BARTHES"
    tracking = 1.7
    length = pdfmetrics.stringWidth(byline, ROMAN, 10) + tracking*(len(byline)-1)
    name = page.beginText((WIDTH-length)/2, HEIGHT-113)
    name.setFont(ROMAN, 10)
    name.setCharSpace(tracking)
    name.textOut(byline)
    name.setCharSpace(0)
    page.drawText(name)
    page.setFont(ITALIC, 10.75)
    page.drawRightString(WIDTH-MARGIN, HEIGHT-156, "… the emphatic truth of gesture")
    page.drawRightString(WIDTH-MARGIN, HEIGHT-170, "on life’s great occasions.")
    page.setFont(ROMAN, 10)
    page.drawRightString(WIDTH-MARGIN, HEIGHT-187, "Baudelaire")


def document(english):
    register()
    if UNKNOWN in english:
        register_unknown()
    if set(english) - set(map(chr, pdfmetrics.getFont(ROMAN).face.charWidths)) - {"\n", UNKNOWN}:
        raise ValueError("The typeface lacks a character in the manuscript.")
    output = BytesIO()
    page = Canvas(output, pagesize=(WIDTH, HEIGHT), invariant=1)
    page.setTitle(TITLE)
    page.setAuthor("Roland Barthes")
    page.setSubject("")
    page.setCreator("")
    page.setProducer("")
    opening(page)
    return output, page


def body(page, english, y):
    for index, paragraph in enumerate(english.split("\n\n")):
        para = list(lines(paragraph, INDENT if index else 0))
        while para:
            room = int((y-65)//LEADING)+1
            take = min(len(para), room)
            if take == len(para)-1 and take > 1:
                take -= 1
            if take < 2 and len(para) > 1:
                take = 0
            for indent, line, extra in para[:take]:
                page.setFont(ROMAN, SIZE)
                if UNKNOWN in line:
                    text = page.beginText(MARGIN+indent, y)
                    text.setWordSpace(extra)
                    for i, part in enumerate(line.split(UNKNOWN)):
                        if i:
                            text.setFont(SYMBOL, SIZE)
                            text.textOut(UNKNOWN)
                        text.setFont(ROMAN, SIZE)
                        text.textOut(part)
                    text.setWordSpace(0)
                    page.drawText(text)
                else:
                    page.drawString(MARGIN+indent, y, line, wordSpace=extra)
                y -= LEADING
            para = para[take:]
            if para:
                folio(page)
                y = HEIGHT-57
    folio(page)


def book(english):
    output, page = document(english)
    body(page, english, HEIGHT-222)
    page.save()
    return output.getvalue()


def proof(left, loose, right):
    """Leave a physical break between the two runs of type."""
    output, page = document(left + "".join(loose) + right)
    body(page, left.strip(), HEIGHT-222)
    for start in range(0, len(loose), 3):
        slips = loose[start:start+3]
        rows = [list(lines(text.strip(), 0)) for text in slips]
        if any(len(row) > 6 or "\n" in text.strip() for row, text in zip(rows, slips)):
            for text in slips:
                body(page, text.strip(), HEIGHT-57)
            continue
        for i, row in enumerate(rows):
            center = HEIGHT/2 + (len(rows)-1-2*i)*82
            y = center + (len(row)-1)*LEADING/2 - 4
            page.setFont(ROMAN, SIZE)
            for _, line, extra in row:
                width = pdfmetrics.stringWidth(line, ROMAN, SIZE)
                if width <= MEASURE:
                    page.drawCentredString(WIDTH/2, y, line)
                else:
                    page.drawString(MARGIN, y, line, wordSpace=extra)
                y -= LEADING
            page.saveState()
            page.setStrokeGray(0.48)
            page.setLineWidth(0.4)
            for x, dx in ((MARGIN, -1), (WIDTH-MARGIN, 1)):
                for dy in (-1, 1):
                    y = center + dy*(len(row)*LEADING/2+14)
                    page.line(x+dx*3, y, x+dx*11, y)
                    page.line(x, y+dy*3, x, y+dy*11)
            page.restoreState()
        folio(page)
    if right:
        body(page, right.strip(), HEIGHT-57)
    page.save()
    return output.getvalue()


def folio(page):
    page.setFont(ROMAN, 10)
    page.drawCentredString(WIDTH/2, 31, str(page.getPageNumber()))
    page.showPage()
