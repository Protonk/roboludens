// The two cursors start at opposite ends. A piece keeps its birthplace.
function openPage(text) {
  const pieces = []
  const rows = text.trim().replace(/\r\n?/g, "\n").split(/\n\s*\n/).map((block, row) => {
    const [fr, ...rest] = block.split("\n")
    const en = rest.join(" ").trim()
    const parts = en.split(/\[([^\[\]]+)\]/g)
    if (!en || parts.some((s, i) => i % 2 ? !s.trim() : /[\[\]]/.test(s)))
      throw Error("Check passage " + (row + 1) + ". Use a French line, then English with [movable words].")
    const line = parts.map((s, i) => i % 2 ? pieces.push({text:s.trim(), row}) - 1 : s)
    return {fr:fr.trim(), line}
  })
  if (pieces.length < 2) throw Error("Put brackets around at least two pieces.")
  return {rows, pieces, order:pieces.map((_,i)=>i), at:[0,pieces.length-1],
          bits:[-1,-1], seat:0, turn:0, offer:null, asked:false, note:""}
}

const names = ["Double", "Gambler"]
const piece = (s, i) => s.pieces[s.order[i]]
const focus = s => s.at[s.seat]
const wrap = (s, i) => (i + s.order.length) % s.order.length
const stride = seat => seat ? -1 : 1

function pageText(s, marked=false) {
  return s.rows.map(row => {
    const en = row.line.map(p => typeof p === "string" ? p :
      (marked ? "[" + piece(s,p).text + "]" : piece(s,p).text)).join("")
    if (marked) return row.fr + "\n" + en
    return row.fr === "*" ? "" : en
  }).filter(Boolean).join("\n\n")
}

// The two signs say whether the pieces are single words. The dial tests
// their last letters. Asking reads the French at their original positions.
function listen(s, i) {
  const p = piece(s,i)
  const cue = s.rows[p.row].fr
  const text = s.asked && cue !== "*" ? cue : p.text
  const words = text.toLowerCase().match(/[\p{L}\p{N}]+/gu) || [text]
  return {sign:words.length === 1 ? "+" : "-", last:words[words.length-1].slice(-1)}
}

function decide(s, net) {
  if (s.offer === null) return {move:"offer", bit:s.bits[s.seat]}
  const a = listen(s,s.offer), b = listen(s,focus(s))
  const key = s.bits[s.seat] + a.sign + b.sign + (a.last === b.last ? "A" : "B")
  const [bit, bet] = net[key]
  const move = !bet || bet === "--" ? "pass" : bet === "+-" ? (s.asked ? "pass" : "ask") : "take"
  return {move, bit}
}

function play(s, deal, move) {
  const {seat,offer} = s, i = focus(s)
  const p = piece(s,i), q = offer === null ? null : piece(s,offer)
  const next = {...s, at:s.at.slice(), bits:s.bits.slice(), asked:false}
  const proposal = decide(s,deal.net)
  next.bits[seat] = proposal.bit
  const who = "The " + names[seat] + (move ? ", at your cue," : "")
  move = move || proposal.move
  if (move === "ask" && q && !s.asked) {
    next.asked = true
    next.note = who + " asks where “" + q.text + "” came from."
    return next
  }
  if (move === "take" && q) {
    next.order = s.order.slice()
    next.order[i] = s.order[offer]
    next.order[offer] = s.order[i]
    // The displaced piece is now the offer going back the other way.
    next.note = who + " takes “" + q.text + "” and sends back “" + p.text + "”."
  } else if (move === "offer") {
    next.offer = i
    next.note = who + " offers “" + p.text + "”."
  } else if (move === "pass") {
    next.offer = null
    next.note = who + " passes."
  } else throw Error("No such move here.")
  // One or two places, using successive decisions from TABANRNG.
  const step = deal.coin[s.turn % deal.coin.length] === "H" ? 1 : 2
  next.at[seat] = wrap(s, i + stride(seat)*step)
  next.turn++
  next.seat = 1-seat
  if (focus(next) === next.offer)
    next.at[next.seat] = wrap(s,focus(next) + stride(next.seat))
  return next
}
