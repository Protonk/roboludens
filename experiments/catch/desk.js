const byId = id => document.getElementById(id)
const template = document.documentElement.outerHTML
const saved = JSON.parse(byId("position").textContent)
const tape = saved ? saved.tape : [openPage(deal.page)]
if (!saved) {
  for (let i=0; i<11; i++) tape.push(play(tape[i],deal))
}
let index = saved ? saved.index : 1
let timer = null
const current = () => tape[index]
const manual = document.querySelectorAll("[data-move]")
const colors = ["red","blue"]

function showPage(s, positions) {
  const page = byId("page")
  page.replaceChildren()
  for (const row of s.rows) {
    const line = document.createElement("div")
    line.className = "line"
    const title = document.createElement("p")
    if (row.fr === "*") {
      line.classList.add("loose")
      title.className = "small"
      title.textContent = "In the margin"
    } else {
      title.lang = "fr"
      title.className = "french"
      title.textContent = row.fr
    }
    line.append(title)
    for (const pos of row.line) {
      if (typeof pos === "string") { line.append(pos); continue }
      const button = document.createElement("button")
      const side = pos === focus(s) ? s.seat : positions.indexOf(pos)
      button.className = "chip" + (side < 0 ? "" : " " + colors[side])
      button.textContent = piece(s,pos).text
      button.dataset.piece = s.order[pos]
      if (s.offer === pos) {
        button.setAttribute("aria-label",button.textContent + ", offered")
        button.setAttribute("aria-disabled","true")
      } else {
        button.addEventListener("click",()=>{
          pause()
          if (focus(s) === pos) return
          const at = s.at.slice()
          at[s.seat] = pos
          add({...s,at,note:"You put “" + piece(s,pos).text + "” in the " + names[s.seat] + "’s hand."})
        })
      }
      line.append(button)
    }
    page.append(line)
  }
}

function show(animate=false) {
  const s = current()
  const positions = s.at.slice()
  if (s.offer !== null) positions[1-s.seat] = s.offer
  const old = new Map()
  if (animate && !matchMedia("(prefers-reduced-motion: reduce)").matches)
    document.querySelectorAll(".chip").forEach(b=>old.set(b.dataset.piece,b.getBoundingClientRect()))
  showPage(s,positions)
  for (const side of [0,1]) {
    const label = side === s.seat ? "to play" : s.offer !== null ? "offers" : "waiting"
    byId("name"+side).textContent = names[side] + " · " + label
    byId("word"+side).textContent = piece(s,positions[side]).text
  }
  byId("arrow").textContent = s.offer === null ? "·" : s.seat ? "↓" : "↑"
  byId("note").textContent = s.note || "The Double opens."
  byId("intervene").textContent = "Play for the " + names[s.seat]
  const source = byId("source")
  source.hidden = !s.asked
  if (s.asked) {
    const row = s.rows[piece(s,s.offer).row]
    source.textContent = (row.fr === "*" ? "In the margin" : row.fr) + "  /  " +
      row.line.map(n => typeof n === "string" ? n : s.pieces[n].text).join("")
  }
  for (const b of manual) {
    b.disabled = (b.dataset.move === "ask" && (s.asked || s.offer===null)) ||
                 (b.dataset.move === "take" && s.offer===null)
  }
  byId("time").max = tape.length-1
  byId("time").value = index
  byId("count").textContent = index + " / " + (tape.length-1)
  byId("undo").disabled = index===0
  byId("redo").disabled = index===tape.length-1
  if (old.size) document.querySelectorAll(".chip").forEach(b=>{
    const from = old.get(b.dataset.piece), to = b.getBoundingClientRect()
    if (!from || Math.abs(from.y-to.y)+Math.abs(from.x-to.x)<2 || !b.animate) return
    b.animate([{transform:"translate("+(from.x-to.x)+"px,"+(from.y-to.y)+"px)",background:"var(--paper)"},
               {transform:"translate(0,0)"}],{duration:440,easing:"ease-out"})
  })
}

function pause() {
  clearInterval(timer)
  timer = null
  byId("run").textContent = "Run"
}
function go(i) {
  pause()
  index=i
  show()
}
function add(s, animate=false) {
  tape.splice(index+1, tape.length, s)
  index++
  show(animate)
}
function step() {
  if (index+1<tape.length) { index++; show(true) }
  else add(play(current(),deal),true)
}
byId("time").oninput = e=>go(Number(e.target.value))
byId("undo").onclick = ()=>go(index-1)
byId("redo").onclick = ()=>go(index+1)
byId("step").onclick = ()=>{ pause(); step() }
byId("run").onclick = ()=>{
  if (timer) return pause()
  byId("run").textContent="Pause"
  step()
  timer=setInterval(step,1650)
}
for (const b of manual) b.onclick=()=>{
  pause()
  add(play(current(),deal,b.dataset.move), true)
}
document.addEventListener("visibilitychange",pause)
function paper(edit) {
  pause()
  byId("heading").textContent=edit ? "Edit the page" : "The World Where We Wrestle"
  byId("write").hidden=!edit
  byId("clean").hidden=edit
  byId("error").textContent=""
  byId("draft").value=pageText(current(),true)
  byId("prose").textContent=pageText(current())
  byId("paper").showModal()
}
byId("edit").onclick=()=>paper(true)
byId("read").onclick=()=>paper(false)
byId("print").onclick=()=>window.print()
byId("apply").onclick=()=>{
  let fresh
  try {fresh=openPage(byId("draft").value)}
  catch(e){byId("error").textContent=e.message;return}
  byId("paper").close()
  add({...fresh,note:"You set a new page. The Double opens."})
}
byId("save").onclick=()=>{
  pause()
  const position = JSON.stringify({tape,index}).replaceAll("<","\\u003c")
  const html=template.replace(/(<script id="position"[^>]*>).*?(<\/script>)/s,(_,a,b)=>a+position+b)
  const link=document.createElement("a")
  link.href=URL.createObjectURL(new Blob(["<!DOCTYPE html>",html],{type:"text/html;charset=utf-8"}))
  link.download="catch-"+index+".html"
  link.click()
  setTimeout(()=>URL.revokeObjectURL(link.href),10000)
}
show()
