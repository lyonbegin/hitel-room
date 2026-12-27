require('./village/game.js')
const sim=startSsam({count:3,land:2,rate:5})
for(let i=0;i<4500;i++){
 let x=sim.nextAsk()
 if(x)sim.play(x.v?x.v.indexOf(Math.max(...x.v)):0)
 else sim.step()
}
let saved=sim.inspect()
console.log({...saved,picks:saved.picks.length})
const again=startSsam({saved,count:3,land:2,rate:5})
require('assert').deepStrictEqual(again.inspect(),saved)
