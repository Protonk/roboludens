function check(ok, reason) {
  if (!ok) throw Error(reason)
}
const start = openPage(deal.page)
const original = JSON.stringify(start)
const offered = play(start, deal)
const asked = play(offered, deal)
check(asked.asked && offered.turn === asked.turn && offered.seat === asked.seat, "ask")
check(asked.bits[0] === start.bits[0], "private bit")
const taken = play(asked, deal)
check(piece(taken,0).text === "reason for being", "one piece")
check(pageText(taken).startsWith("The reason for being of the catch"), "into the text")
check(taken.offer === 0 && piece(taken,taken.offer).row !== 0, "displaced piece offered back")
check(!pageText(taken).includes("·"), "margin excluded")
check(pageText(play(offered,deal,"pass")) === pageText(start), "pass")
check(play(offered,deal,"offer").offer === focus(offered), "counteroffer")
check(pageText(openPage(pageText(taken,true))) === pageText(taken), "editable page")

let state = start
for (let n=1; n<=3000; n++) {
  state = play(state,deal)
  check(state.order.some(i=>i===focus(state)) && state.offer!==focus(state), "cursor")
  check([...state.order].sort((a,b)=>a-b).every((i,j)=>i===j), "piece lost or duplicated")
  if (n===11) check(pageText(state).includes("his partner’s virtue"), "eleventh move")
}
check(original===JSON.stringify(start), "original overwritten")

// A change in just the French should be able to change a reply to a question.
function exchange(fr) {
  const a = openPage(fr+"\n[red]\n\ndeux mots\n[one day]")
  return play(play(play(a,deal),deal),deal)
}
check(exchange("un mot").order[0] !== exchange("mot").order[0], "source ignored")
