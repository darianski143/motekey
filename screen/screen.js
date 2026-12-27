'use strict';
{
let spun=0,landing;
const esc=t=>String(t).replace(/[&<>"]/g,c=>'&#'+c.charCodeAt()+';'); // app and remote names come from the TV
const $=i=>document.getElementById(i), still=matchMedia('(prefers-reduced-motion: reduce)');
const KEYS=['Netflix','Prime Video','YouTube','Media Player','TCL Channel','Disney+'];
const HUE=['#ff6b6b','#ffd166','#06d6a0','#4cc9f0','#b388ff','#ff9f43'];
const mix=(c,p)=>'rgb('+[1,3,5].map((at,i)=>Math.round(parseInt(c.slice(at,at+2),16)*p+[20,33,61][i]*(1-p)))+')'; // over the navy
const hues=i=>`--c:${HUE[i]};--c14:${mix(HUE[i],.14)};--c42:${mix(HUE[i],.42)};--c50:${mix(HUE[i],.5)}`;
// The RC833A on a 200x1000 body: [x,y,r] keys, then where each app button sits
const DOTS=[[40,42,21],[100,42,3],[160,42,21],...[93,138,183,228].flatMap(y=>[[40,y,18],[100,y,18],[160,y,18]]),...[37,79,121,163].map(x=>[x,271,15]),[42,464,21],[158,464,21],[100,490,24],[42,517,21],[158,517,21],[100,570,21],[100,622,21],[100,368,76]];
const AT=[[40,680],[100,680],[160,680],[40,740],[100,740],[160,740]];
const BY=$('by').innerHTML;
const svg=(d,w=2)=>`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${d}</svg>`;
const I={tv:svg('<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 21h8"/>'),check:svg('<path d="m5 12.5 4.5 4.5L19 7.5"/>',2.6),alert:svg('<path d="M12 7v6.5M12 17.4v.1"/>',3),
 power:svg('<path d="M12 4v8M7 7a7 7 0 1 0 10 0"/>'),down:svg('<path d="M12 4v11M7 10.5l5 5 5-5M5 20h14"/>'),play:svg('<circle cx="12" cy="12" r="9"/><path d="m10 8.5 5.5 3.5-5.5 3.5z"/>'),menu:svg('<path d="M5 7h14M5 12h14M5 17h14"/>'),info:svg('<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 7.8v.1"/>'),rem:svg('<rect x="7" y="2.5" width="10" height="19" rx="4"/><circle cx="12" cy="8" r="2"/><path d="M10.5 14.5h.01M13.5 14.5h.01M10.5 17.5h.01M13.5 17.5h.01"/>'),back:svg('<path d="M19 12H5m6-6-6 6 6 6"/>'),house:svg('<path d="m4 11 8-7 8 7v9h-5v-6H9v6H4z"/>'),
 u:svg('<path d="m6 15 6-6 6 6"/>'),d:svg('<path d="m6 9 6 6 6-6"/>'),l:svg('<path d="m15 6-6 6 6 6"/>'),r:svg('<path d="m9 6 6 6-6 6"/>')};
const start=JSON.parse(Native.start()); // {first, remote, version}
// b: 0 the menu row, 1 Update, 2 Release notes. map: the package each button opens. job: what the updater is busy with.
const S={scene:'',ready:0,tour:0,b:0,notes:false,f:0,m:0,remote:start.remote,known:false,map:Array(6).fill(null),row:0,power:'on',upd:'idle',job:null,prog:0,have:start.version,next:'',news:[],want:false,mine:[],mineOf:'',who:null,apps:[],label:{},stamp:{}};
const rest=()=>{S.b=0;S.want=false;S.notes=false;return S.job||(S.known?'found':'idle')};
const missing=a=>a&&!S.apps.includes(a), nm=a=>esc(S.label[a]||a);
const letters=new Set(); // apps whose icon could not be read show their first letter
const letter=a=>`<span class="app">${esc((S.label[a]||a)[0])}</span>`;
const badge=a=>!a?`<span class="app">${I.tv}</span>`:letters.has(a)?letter(a):`<img class="app" src="icon/${esc(a)}?${S.stamp[a]}" data-a="${esc(a)}" alt="">`;
document.addEventListener('error',e=>{const a=e.target.dataset&&e.target.dataset.a;if(a){letters.add(a);e.target.outerHTML=letter(a)}},true);
const ok=t=>`<div class="hint"><span class="cap">OK</span>${t}</div>`;

const ci=(x,y,r,f)=>`<circle cx="${x}" cy="${y}" r="${r}" fill="${f}"/>`;
// What lights up on the drawn remote for each press. Back and Home sit where they are on the RC833A.
const wedge=d=>{const p=(r,t)=>{const a=(d+t)*Math.PI/180;return `${(100+r*Math.cos(a)).toFixed(1)} ${(368+r*Math.sin(a)).toFixed(1)}`};return `<path d="M${p(76,-43)}A76 76 0 0 1 ${p(76,43)}L${p(40,40)}A40 40 0 0 0 ${p(40,-40)}Z"/>`};
const SPOT={up:[100,368,76,wedge(-90)],right:[100,368,76,wedge(0)],down:[100,368,76,wedge(90)],left:[100,368,76,wedge(180)],ok:[100,368,33],back:[42,464,21],home:[158,464,21],...Object.fromEntries(AT.map(([x,y],i)=>[i+1,[x,y,24,,HUE[i]]]))};
const spots=()=>Object.entries(SPOT).map(([k,[x,y,r,d,c]])=>`<g class="hit" data-hit="${k}" style="--c:${c||'#fff'}">${d||`<circle cx="${x}" cy="${y}" r="${r}"/>`}<circle class="wave" cx="${x}" cy="${y}" r="${r}"/></g>`).join('');
function tap(k){ // the button dips and glows, and a ring spreads from it
  const g=$('mine').querySelector(`[data-hit="${k}"]`),[lit,wave]=g.children;
  for(const e of[lit,wave])e.getAnimations().forEach(a=>a.cancel());
  const dip=still.matches?{}:{transform:'scale(.86)'};
  lit.animate([{opacity:1,...dip},{opacity:1,transform:'none',offset:.35},{opacity:0,transform:'none'}],{duration:620,easing:'ease-out'});
  if(!still.matches)wave.animate([{opacity:.9,transform:'scale(1)'},{opacity:0,transform:`scale(${SPOT[k][2]>70?1.3:2.1})`}],{duration:620,easing:'cubic-bezier(.16,1,.3,1)'});
}
$('mine').innerHTML=`<svg viewBox="0 0 200 1000" aria-hidden="true"><rect width="200" height="1000" rx="14" fill="#53648f"/>${DOTS.map(d=>ci(...d,'#18223d')).join('')}${ci(100,368,33,'#2b3860')}${[21,137].map(x=>`<rect x="${x}" y="548" width="42" height="96" rx="21" fill="#18223d"/>`).join('')}${['#ff5d5d','#62c65b','#ffc94d','#5b8dff'].map((c,i)=>ci(37+i*42,271,7,c)).join('')}${AT.map(([x,y],i)=>`${ci(x,y,24,'#18223d')}<g class="a">${ci(x,y,24,HUE[i])}<circle class="halo" cx="${x}" cy="${y}" r="24"/></g>`).join('')}${spots()}</svg><span class="tag" hidden>${svg('<path d="m7 7.5 10 9-5 4.5V3l5 4.5-10 9"/>')}<b id="rname"></b></span>`;
function fly(from){ // the remote's app buttons, or the big logo's dots, become the six dots
  if(still.matches||!from&&!S.remote)return;
  $('panel').animate([{opacity:0},{opacity:0,offset:.55},{opacity:1}],620); // the dots pass here first
  from=from||AT.map(([x,y])=>[1624+x,150+y,24]);
  $('dots').classList.add('flying');clearTimeout(landing);landing=setTimeout(()=>$('dots').classList.remove('flying'),300);
  [...$('dots').children].forEach((k,i)=>{const cx=$('dots').offsetLeft+k.offsetLeft+116,cy=$('dots').offsetTop+k.offsetTop+116;
    k.firstChild.animate([{transform:`translate(${from[i][0]-cx}px,${from[i][1]-cy}px) scale(${from[i][2]/116})`,backgroundColor:HUE[i]},{}],{duration:680,delay:i*28,fill:'backwards',easing:'cubic-bezier(.16,1,.3,1)'})});
}
// Big names shrink until they fit; only the longest get cut with …
function fit(h){
  if(!h)return;h.style.fontSize='';h.classList.remove('cut');const full=parseFloat(getComputedStyle(h).fontSize);
  for(const[k,lines]of[[1,2],[.8,2],[.64,3],[.5,3]]){h.style.fontSize=full*k+'px';if(h.scrollWidth<=h.clientWidth+1&&h.offsetHeight<=full*k*1.1*lines)return}
  h.classList.add('cut');
}
// A selected name that is too long rolls past, waits at the start, then goes again
function roll(el,text,on){
  const key=on+text;if(el.dataset.roll===key)return;
  if(el.edge)el.edge.cancel();el.textContent=text;el.classList.remove('roll');delete el.dataset.roll;
  if(!el.clientWidth)return; // hidden, so measure it next time
  el.dataset.roll=key;
  if(!on||still.matches||el.scrollWidth<=el.clientWidth+1)return;
  el.classList.add('roll');el.innerHTML='<span class="run"></span>';
  const run=el.firstChild;run.textContent=run.dataset.t=text;
  const far=run.offsetWidth+72,ms=1300+far/90*1000,at=1300/ms,t={duration:ms,iterations:Infinity};
  run.animate([{transform:'none'},{transform:'none',offset:at},{transform:`translateX(${-far}px)`}],t);
  el.edge=el.animate([{'--edge':1},{'--edge':1,offset:at},{'--edge':0,offset:Math.min(at+.04,.9)},{'--edge':0,offset:.97},{'--edge':1}],t);
}
function draw(){
  const seen=S.scene==='intro'&&S.beat||S.scene==='home'&&S.tour||S.remote&&(S.scene==='home'||S.scene==='menu'&&S.m===1);
  $('home').classList.toggle('unnamed',!!S.first);
  $('mine').className=(S.scene==='intro'?'all bare':S.f>5?'all':'')+(S.power==='on'||S.tour?'':' asleep')+(seen?'':S.scene==='pick'||S.scene==='done'||S.scene==='menu'&&S.m!==1?' away quick':' away');$('home').classList.toggle('solo',!S.remote&&!S.tour);
  const ask=nextKey();document.querySelectorAll('#mine .hit').forEach(g=>g.classList.toggle('ask',g.dataset.hit===String(ask)));
  if(S.scene==='menu')drawMenu();
  document.querySelectorAll('#mine .a').forEach((a,i)=>a.classList.toggle('lit',i===S.f));
  const live=S.power==='on'||S.tour;
  $('dots').innerHTML||( $('dots').innerHTML=KEYS.map((k,i)=>`<button class="key" tabindex="-1" data-f="${i}" style="${hues(i)}"><span class="dot"></span><span class="name">${k}</span><span class="goes"></span></button>`).join(''));
  [...$('dots').children].forEach((b,i)=>{const a=S.map[i],m=missing(a);
    b.className='key'+(a&&!m?' set':'')+(live?'':' asleep')+(S.f===i?' on':'');
    const inner=m?I.alert:a?badge(a):I.tv,d=b.firstChild; if(d.dataset.v!==inner){d.innerHTML=inner;d.dataset.v=inner}
    const mine=a&&!m; // your app on top, the button it sits on below
    roll(b.children[1],a?S.label[a]||a:KEYS[i],S.f===i&&S.scene==='home'); b.lastChild.textContent=m?'Not installed':mine?KEYS[i]:'TV default'; b.lastChild.classList.toggle('warn',!!m)});
  const st={on:['motekey is on',I.check],off:['motekey is off',I.power],stuck:['Not started yet',I.alert]}[S.power];
  $('foot').innerHTML=`<button tabindex="-1" data-f="6" class="pill${live?'':' bad'}${S.f===6?' on':''}">${st[1]}${st[0]}</button><button tabindex="-1" data-f="7" class="pill${S.f===7?' on':''}">${I.menu}Menu${S.known?'<i class="flag"></i>':''}</button>`;
  if(S.tour)$('foot').innerHTML=`<span class="steps">${[1,2,3,4].map(n=>`<i class="${n<=S.tour?'y':''}"></i>`).join('')}</span><span class="calm">${S.first?'Just practice. Nothing is saved yet.':'Just practice. Your own buttons stay as they are.'}</span>`;
  $('panel').innerHTML=panel();fit($('panel').querySelector('h2'));
  const say=S.scene==='home'||S.scene==='menu'?[...$(S.scene==='menu'?'info':'panel').querySelectorAll('h2,p,li,.act.on')].map(e=>e.textContent).join('. '):S.scene==='intro'?[...$('intro').querySelectorAll('h2,p')].map(e=>e.textContent).join('. '):S.scene==='splash'?(S.why==='welcome'?'Welcome to motekey':'motekey'):S.scene==='pick'?opts()[S.row].label:S.scene!=='done'?'':[...$('done').querySelectorAll('h2,p')].map(e=>e.innerHTML.replace('<br>',' ')).join('. ');
  if($('live').textContent!==say)$('live').textContent=say;
}
/* Tutorial: practice on the real screen. 1 move to YouTube, 2 open it, 3 choose an app, 4 press the button, 5 done.
   It works on an empty copy of the buttons, so nothing the person has set can change. */
const GOAL=2, leave=()=>`<div class="hint quiet"><span class="cap">Back</span>${S.first?'Skip':'Leave'} the tutorial</div>`;
let kept;
const goodbye=()=>setTimeout(()=>Native.leave(),220); // the press is seen first
/* Start screen: the logo's dots light up one by one, then fly out and become the six buttons.
   why: 'open' is a normal start, 'first' goes on to the intro, 'welcome' closes the first run. Any key skips it. */
let landing2,turn=start.turn;
/* One animation per normal start, in turn: the dots light up as above, then these, then from the top. Never on the first run or the welcome.
   Each gives dot i its [keyframes, duration, delay]. Dots sit 18.75 apart sideways and 19.5 down, in the logo's own units. */
const X=i=>i%3*18.75,Y=i=>(i>2)*19.5,RING=[0,1,2,5,4,3],at=(x,y,s=1,offset)=>({transform:`translate(${x}px,${y}px) scale(${s})`,...(offset&&{offset})});
const DANCE=[
  i=>[[at(0,0),at(0,0,0,.4),at(0,0,0,.55),at(0,0,1.18,.8),at(0,0)],750,i*80], // vanish and return one by one
  i=>[[at(0,0),at(0,-11,1,.35),at(0,3,1,.7),at(0,0)],600,i%3*110+(i>2)*55], // a wave
  i=>[[0,1,2,3,4,5,6].map(k=>{const p=RING[(RING.indexOf(i)+k)%6];return at(X(p)-X(i),Y(p)-Y(i))}),1300,0], // run around in a ring
  i=>{const x=18.75-X(i),y=9.75-Y(i);return[[at(0,0),at(x,y,.7,.35),at(x,y,.7,.5),at(-x/4,-y/4,1,.75),at(0,0)],950,0]}, // gather and burst
  i=>[[{...at(0,0),opacity:1},{...at(0,26,.6,.3),opacity:0},{...at(0,-34,1,.31),opacity:0},{...at(0,3,1,.75),opacity:1},{...at(0,0),opacity:1}],850,[0,2,4,1,3,5][i]*60], // fall and rain back in
  i=>[[at(0,0),at(0,0,.45,.3),at(0,0,1.25,.65),at(0,0)],420,[0,4,2,3,1,5][i]*130]]; // pressed like buttons
function splash(why){
  const el=$('splash');S.why=why;S.first=why==='first';el.className='scene off '+why;
  el.innerHTML=(why==='welcome'?'<p>Welcome to</p>':'')+$('home').querySelector('.logo').outerHTML;
  const big=el.querySelector('svg');big.setAttribute('class','big');
  [...big.querySelector('g').children].forEach((d,i)=>d.style.animationDelay=(why==='welcome'?500:250)+i*140+'ms');
  let ms=1600;
  if(why==='open'&&!still.matches){
    const n=turn;turn=(turn+1)%(DANCE.length+1);Native.turn(turn);
    if(n){el.classList.add('dance');ms=0;
      [...big.querySelector('g').children].forEach((d,i)=>{const[k,duration,wait]=DANCE[n-1](i),delay=350+wait;d.animate(k,{duration,delay,easing:'ease-in-out'});ms=Math.max(ms,delay+duration+150)})}
  }
  void el.offsetWidth;show('splash');
  clearTimeout(landing2);landing2=setTimeout(land,still.matches?1200:why==='welcome'?2300:ms);
}
function land(){
  clearTimeout(landing2);if(S.scene!=='splash')return;
  if(S.ready<3){landing2=setTimeout(land,60);return} // the apps are still being read
  if(S.why==='first')return intro(0);
  const st=$('stage').getBoundingClientRect(),k=st.width/1920,el=$('splash');
  el.getAnimations({subtree:true}).forEach(a=>a.finish());
  const from=[...el.querySelector('g').children].map(d=>{const b=d.getBoundingClientRect();return[(b.x+b.width/2-st.x)/k,(b.y+b.height/2-st.y)/k,b.width/2/k]});
  el.classList.add('flown');
  if(S.why==='welcome'){S.welcomed=true;Native.welcomed()}
  S.f=0;show('home');fly(from);
}
/* The very first start: a question, then the remote with its six buttons lighting up, then the tutorial.
   After the start screen, motekey's name stays off until the welcome at the end. */
const INTRO=['<h2>Tired of a button you never use?</h2>',`<h2>Make it yours</h2><p>Your remote has six app buttons. You choose what each one opens.</p>${ok('Show me how')}`];
function intro(beat){
  clearTimeout(landing2);S.beat=beat;
  if(!beat){S.first=S.remote=true;hold();S.f=0;landing2=setTimeout(()=>intro(1),2800)}
  $('intro').innerHTML=INTRO[beat];show('intro');
  if(beat&&!still.matches)document.querySelectorAll('#mine .a').forEach((a,i)=>a.animate([{opacity:.12},{opacity:1}],{duration:260,delay:480+i*130,fill:'backwards'}));
}
const hold=()=>{if(!kept)kept=S.map;S.map=Array(6).fill(null)}; // practice never touches the real buttons
function startTour(from){hold();S.tour=1;S.f=0;show('home');fly(from)}
function stopTour(){if(kept)S.map=kept;kept=null;if(!S.tour)return;S.tour=0;if(S.scene==='pick'||S.scene==='done')grow(false)}
const nextKey=()=>S.scene!=='home'?null:S.tour===1?(S.f%3<2?'right':'up'):S.tour===2?'ok':S.tour===4?(S.power==='on'?GOAL+1:'ok'):null;
function tourPanel(){const k=KEYS[GOAL];
  return {1:`<h2>Six dots, six buttons</h2><p>Each dot is an app button on your remote. Go to <b>${k}</b> with the arrows.</p>`,
    2:`<h2>Now open it</h2><p>Press <b>OK</b> to choose what the ${k} button opens.</p>`,
    4:`<h2>${nm(S.map[GOAL])} is set</h2><p>${S.power==='on'?`Try it: press the <b>${k}</b> button on your remote.`:`The button works once motekey is on. Press <b>OK</b> to go on.`}</p>`}[S.tour]+leave()}
function tourPress(k){
  if(S.tour===5){if(k==='ok'||k==='back'){const w=S.first;stopTour();w?splash('welcome'):show('home')}return}
  if(S.tour===3){const n=opts().length;
    if(k==='back'||k==='left'){S.tour=2;return closePick(false)}
    if(k==='ok'&&S.row>0){S.tour=4;return closePick(true)}
    const to=Math.max(0,Math.min(n-1,S.row+({up:-1,down:1}[k]||0)));if(to!==S.row){S.row=to;moveRow();draw()}return}
  if(k==='back'){const w=S.first;stopTour();if(w)return splash('welcome');S.m=2;return show('menu')}
  if(S.tour===1){
    const f=S.f,to=k==String(GOAL+1)?GOAL:{left:f%3?f-1:f,right:f%3<2?f+1:f,up:f<3?f:f-3,down:f<3?f+3:f}[k];
    if(to===undefined)return;S.f=to;if(to===GOAL)S.tour=2;return draw()}
  if(S.tour===2&&k==='ok'){S.tour=3;return openPick()}
  if(S.tour===4&&(k==String(GOAL+1)||S.power!=='on'&&k==='ok')){S.tour=5;const a=S.map[GOAL];
    $('done').innerHTML=`<div class="say"><h2>${nm(a)} opens</h2><p>${S.power==='on'?'Buttons you set work like this<br>from any screen on the TV.':'Once motekey is on, buttons you set<br>work like this from any screen.'}</p><p class="undo">To undo one, choose TV default.</p><div class="hint"><span class="cap">OK</span>Finish</div></div>${badge(a)}`;
    fit($('done').querySelector('h2'));grow(true);show('done')}
}
function panel(){
  if(S.tour)return tourPanel();
  const f=S.f,live=S.power==='on';
  if(f<6){const a=S.map[f],m=missing(a);
    const line=m?`It is not installed any more. For now, the <b>${KEYS[f]}</b> button does what the TV normally does.`:a?`Opens from the <b>${KEYS[f]}</b> button${live?'':' once motekey is on'}`:'Does what the TV normally does';
    return `<h2>${a?nm(a):KEYS[f]}</h2><p>${line}</p>${ok(a?'Choose another app':'Choose an app')}${live?'<div class="also">Or press an app button on your remote to jump to it.</div>':''}`}
  if(f===6)return {on:`<h2>motekey is on</h2><p>Your buttons open the apps you chose.</p>`,off:`<h2>motekey is off</h2><p>The app buttons do what the TV normally does. Turn it on in Accessibility settings.</p>`,
    stuck:`<h2>Not started yet</h2><p>motekey is turned on, but the TV has not started it. Run the installer from your PC again to allow it.</p>`}[S.power]+ok('Open Accessibility settings');
  return `<h2>Menu</h2><p>${S.known?`<b>Version ${esc(S.next)} is ready to install.</b>`:'Updates, your remote, the tutorial and about.'}</p>${ok('Open the menu')}`;
}
const v=()=>esc(S.have), nx=()=>esc(S.next);
const act=(i,t)=>`<button class="act${S.b===i?' on':''}" tabindex="-1" data-b="${i}">${t}</button>`;
function updates(){
  return {idle:`<h2>Version ${v()}</h2><p>Installed on this TV.</p>${ok('Check for updates')}`,
    checking:`<h2>Checking…</h2><p>Looking for a newer version on GitHub.</p>`,
    latest:`<h2>Up to date</h2><p>${v()} is the latest version.</p>${ok('Check again')}`,
    mine:`<h2>New in ${esc(S.mineOf)}</h2><ul>${S.mine.map(n=>`<li>${esc(n)}</li>`).join('')}</ul>${ok('Close')}`,
    soon:`<h2>Almost ready</h2><p>A new version is out, but it is still being prepared. Try again in a minute.</p>${ok('Try again')}`,
    offline:`<h2>No connection</h2><p>motekey could not reach GitHub. Check the TV’s internet, then try again.</p>${ok('Try again')}`,
    found:S.notes?`<h2>New in ${nx()}</h2><ul>${S.news.map(n=>`<li>${esc(n)}</li>`).join('')}</ul><div class="acts">${act(1,'Update')}${act(2,'Close')}</div>`:`<h2>${nx()} is here</h2><p>You have ${v()}. Your buttons stay as they are.</p><div class="acts">${act(1,'Update')}${act(2,'Release notes')}</div>`,
    loading:`<h2>Downloading</h2><p>Version ${nx()}</p><div class="load">${HUE.map((c,i)=>`<i style="--c:${c}" class="${i<S.prog?'y':''}"></i>`).join('')}</div>`,
    failed:`<h2>Not installed</h2><p>Android did not install the update. You still have ${v()}.</p>${ok('Try again')}`,
    confirm:`<h2>Almost done</h2><p>Confirm the installation on the next screen.</p>`}[S.upd];
}
function drawMenu(){
  const rows=[[I.down,'Updates',`<em>${v()}</em>`],[I.rem,'Show remote',`<i class="sw${S.remote?' y':''}"></i>`],[I.play,'Tutorial',''],[I.info,'About','']];
  if(!$('items').children.length)$('items').innerHTML=rows.map((x,i)=>`<button class="item" tabindex="-1" data-m="${i}">${x[0]}<span>${x[1]}</span>${x[2]}</button>`).join('');
  [...$('items').children].forEach((b,i)=>b.classList.toggle('on',i===S.m&&!S.b));
  const up=$('items').children[0];up.classList.toggle('new',S.known);up.querySelector('span').textContent=S.known?'New update':'Updates';up.querySelector('em').textContent=S.known?S.next:S.have;
  $('items').querySelector('.sw').classList.toggle('y',S.remote);
  if($('info').classList.contains('slim')&&S.m!==1&&!still.matches)$('info').animate([{opacity:0},{opacity:0,offset:.4},{opacity:1}],280);
  $('info').classList.toggle('slim',S.m===1);$('info').classList.toggle('about',S.m===3);
  $('info').innerHTML=[updates,()=>`<h2>Remote is ${S.remote?'shown':'hidden'}</h2><p>${S.remote?'It stands next to your buttons and lights up the one you are on.</p>'+(S.who?`<p class="model">Model: TCL ${esc(S.who.model)}</p>`:''):'The main screen shows only your six buttons.</p>'}${ok(S.remote?'Hide it':'Show it')}`,
    ()=>`<h2>Tutorial</h2><p>Set up a button in four small steps. It is only practice, so your own buttons stay as they are.</p>${ok('Start')}`,
    ()=>`<h2>motekey</h2><p>Hotkeys for your TV remote<br>Version ${v()}</p><p class="small">It cannot read your screen, and it goes online only to check for updates.</p><p class="small">github.com/razandtim/motekey</p>${BY}<p class="made">Developed by Razvan Andrei Timofte</p><p class="fine">An independent project, not affiliated with TCL, Google or any other brand.</p>`][S.m]();
}
function update(){
  if(S.job||S.upd==='confirm')return;
  if(S.upd==='mine'){S.upd='latest';return draw()}
  S.want=false;
  const get=S.known;S.b=0;S.notes=false;S.prog=0;S.upd=S.job=get?'loading':'checking';draw();
  get?Native.install():Native.check();
}
const opts=()=>[{app:null,label:'TV default'},...S.apps.map(a=>({app:a,label:S.label[a]}))];
function drawRows(){
  const cur=S.map[S.f],o=opts();
  $('rows').innerHTML=o.map((x,i)=>`<button tabindex="-1" data-row="${i}" class="row${i===S.row?' on':''}">${badge(x.app)}<span class="t">${esc(x.label)}</span><span class="used">${x.app?S.map.map((a,j)=>a===x.app&&j!==S.f?`<i style="--c:${HUE[j]}" title="${KEYS[j]}"></i>`:'').join(''):''}</span>${x.app===cur?I.check:''}</button>`).join('');
  moveRow();
}
function moveRow(){
  const o=opts(),h=o.length*104,y=Math.max(Math.min(90,540-52-S.row*104),Math.min(90,990-h));
  [...$('rows').children].forEach((r,i)=>{r.classList.toggle('on',i===S.row);roll(r.querySelector('.t'),o[i].label,i===S.row)});
  $('rows').style.transform=`translateY(${y}px)`;
  const a=o[S.row].app,cur=S.map[S.f];queueMicrotask(()=>fit($('say').querySelector('h2')));
  $('say').innerHTML=`<h2>${a?nm(a):KEYS[S.f]}</h2><p>${a?`opens from the<br><b>${KEYS[S.f]}</b> button`:'does what the TV<br>normally does'}</p><div class="hint">${S.tour?(a?'<span class="cap">OK</span><span class="t">Choose '+nm(a)+'</span>':`<span class="cap down">${I.d}</span>Go down to an app you like`):`<span class="cap">Back</span><span class="t">${missing(cur)||!cur?'Leave it as it is':'Keep '+nm(cur)}</span>`}</div>`;
}
function grow(open){
  const i=S.f,x=96+(i%3)*304,y=178+(i/3|0)*(232+34+(document.querySelector('.key').offsetHeight-232)),k=232/1680,el=$('field');
  const small=`translate(${x+680}px,${y+300}px) scale(${k})`; el.style.setProperty('--c',HUE[i]);
  el.getAnimations().forEach(a=>a.cancel()); el.style.visibility=open?'visible':'hidden';
  if(still.matches)return;
  const vis={visibility:'visible'};
  el.animate(open?[{transform:small,...vis},{transform:'none',...vis}]:[{transform:'none',...vis},{transform:small,...vis}],{duration:open?460:340,easing:open?'cubic-bezier(.16,1,.3,1)':'cubic-bezier(.3,0,.1,1)'});
}
function show(s){S.scene=s;for(const n of['home','menu','pick','done','splash','intro'])$(n).classList.toggle('off',n!==s);draw()}
function openPick(){S.row=Math.max(0,opts().findIndex(o=>o.app===S.map[S.f]));drawRows();grow(true);show('pick')}
function closePick(save){if(save){S.map[S.f]=opts()[S.row].app;if(!S.tour)Native.set(S.f,S.map[S.f],S.label[S.map[S.f]]||null)}grow(false);show('home')}
/* Hold OK on Updates: what is new in the version you have, with a little dance of the logo */
function mine(){
  if(S.scene!=='menu'||S.m||S.b||S.tour)return;
  if(S.upd==='checking'){S.want=true;return} // shown as soon as GitHub answers
  if(S.upd!=='latest'||!S.mine.length)return;
  S.upd='mine';draw();if(still.matches)return;
  const f=DANCE[Math.floor(Math.random()*DANCE.length)];
  [...$('menu').querySelector('.logo g').children].forEach((d,i)=>{const[k,duration,delay]=f(i);d.animate(k,{duration,delay,easing:'ease-in-out'})});
}
function press(k,light=true){
  if(!S.scene)return;if(light)tap(k);
  if(S.scene==='intro')return k==='back'?goodbye():S.beat?(k==='ok'&&startTour()):intro(1);
  if(S.scene==='splash'){return land()}
  if(S.tour)return tourPress(k);
  if(/^[1-6]$/.test(k)){const i=k-1;
    if(S.scene==='pick')closePick(false);S.upd=rest();S.f=i;return show('home')}
  if(S.scene==='pick'){const n=opts().length;
    if(k==='up'&&S.row>0){S.row--;moveRow();draw()} if(k==='down'&&S.row<n-1){S.row++;moveRow();draw()}
    if(k==='ok')closePick(true); if(k==='back'||k==='left')closePick(false); return}
  if(S.scene==='menu'){
    if(S.b){
      if(k==='ok'){if(S.b===1)return update();S.notes=!S.notes;return draw()}
      if(k==='back'&&S.notes)S.notes=false;
      else if(k==='back'||k==='left')S.b=k==='left'?S.b-1:0;
      else if(k==='right')S.b=2;
      if(!S.b)S.notes=false;return draw()}
    if(S.m===0&&S.upd==='found'&&(k==='ok'||k==='right')){S.b=1;return draw()}
    if(k==='back'||k==='left'){S.upd=rest();return show('home')}
    if(k==='ok'){if(S.m===0)return update();if(S.m===1){S.remote=!S.remote;Native.showRemote(S.remote);draw()}if(S.m===2)startTour();return}
    const to=Math.max(0,Math.min(3,S.m+({up:-1,down:1}[k]||0)));if(to!==S.m){S.upd=rest();S.m=to;draw()}return}
  if(k==='back')return goodbye();
  if(k==='ok')return S.f<6?openPick():S.f===6?setTimeout(()=>Native.settings(),220):(S.m=0,show('menu'));
  const f=S.f,to={left:f<6?(f%3?f-1:f):6,right:f<6?(f%3<2?f+1:f):7,up:f<3?f:f<6?f-3:f-3,down:f<3?f+3:f<6?(f===3?6:7):f}[k];
  if(to!==undefined&&to!==f){S.f=to;draw()}
}
$('stage').addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;
  if(b.dataset.b){S.b=+b.dataset.b;press('ok')}else if(b.dataset.row){S.row=+b.dataset.row;press('ok')}else if(b.dataset.f&&S.tour){if(+b.dataset.f===GOAL&&S.tour<3)press(S.tour===1?String(GOAL+1):'ok')}else if(b.dataset.f){S.f=+b.dataset.f;draw();press('ok')}else if(b.dataset.m){const m=+b.dataset.m;S.b=0;S.notes=false;if(m!==S.m){S.upd=rest();S.m=m;draw()}press('ok')}});
$('stage').addEventListener('wheel',e=>{if(S.scene!=='pick')return;e.preventDefault();if(Math.abs(e.deltaY)<4||e.timeStamp-spun<70)return;spun=e.timeStamp;press(e.deltaY>0?'down':'up')},{passive:false});
/* Called by MainActivity */
const news={ // what the updater says
  found:u=>{S.known=true;S.next=u.version;S.news=u.notes;return 'found'}, latest:u=>{S.known=false;S.mine=u.notes||[];S.mineOf=u.version||S.have;return 'latest'},
  loading:u=>{S.prog=u.step;return 'loading'}, cancelled:()=>'found'};
window.motekey={
  press,hold:mine,
  apps(list){ // [{pkg, label, stamp}] of everything that can be opened
    list.sort((a,b)=>a.label.localeCompare(b.label));letters.clear();
    const was=S.scene==='pick'?opts()[S.row].app:null;
    S.apps=list.map(a=>a.pkg);for(const a of list){S.label[a.pkg]=a.label;S.stamp[a.pkg]=a.stamp}
    if(S.scene==='pick'){S.row=Math.max(0,opts().findIndex(o=>o.app===was));drawRows()}
    S.ready|=1;if(S.scene)draw()},
  buttons(list){ // [{pkg, label}] per button, as saved
    const map=list.map(b=>b.pkg||null);for(const b of list)if(b.pkg&&!S.apps.includes(b.pkg))S.label[b.pkg]=b.label||b.pkg;
    if(kept)kept=map;else S.map=map;S.ready|=2;if(S.scene)draw()},
  power(p){if(p!==S.power){S.power=p;if(S.scene)draw()}},
  remote(who){S.who=who;$('rname').textContent=who?who.name:'';$('rname').parentNode.hidden=!who;if(S.scene)draw()},
  update(u){ // quiet: the check made when motekey opens, which only speaks up when there is something new
    if(u.quiet&&(u.is!=='found'||S.job||S.upd!=='idle'))return;
    S.job=u.is==='loading'?'loading':null;S.upd=news[u.is]?news[u.is](u):u.is;if(S.scene)draw();if(S.want){S.want=false;mine()}},
  open(){if(S.scene==='pick'||S.scene==='done')grow(false);const first=start.first&&!S.welcomed;stopTour();S.upd=rest();splash(first?'first':'open')},
  back(){if(S.upd==='confirm')setTimeout(()=>{if(S.upd==='confirm'){S.upd=rest();draw()}},1500)}, // Android's install screen was left
};
// Measured from the layout: in a WebView, innerWidth can still be in the TV's own pixels when the page starts
const size=()=>{const{clientWidth:w,clientHeight:h}=document.body,k=Math.min(w/1920,h/1080);$('stage').style.transform=`translate(${(w-1920*k)/2}px,${(h-1080*k)/2}px) scale(${k})`};
new ResizeObserver(size).observe(document.body);size();
Native.ready();
document.fonts.load('600 32px Outfit').catch(()=>{}).then(()=>splash(start.first?'first':'open'));
}
