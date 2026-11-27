// Prueba offline en Edge/Chromium mediante CDP, sin npm ni tocar el navegador personal.
// Uso en Windows: node scripts/probar_maqueta_mapa.mjs [directorio de capturas]
import {spawn} from 'node:child_process';
import {mkdtemp,readFile,rm,mkdir,writeFile} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import path from 'node:path';
import {fileURLToPath,pathToFileURL} from 'node:url';
import assert from 'node:assert/strict';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const output=path.resolve(process.argv[2]||path.join(process.env.LOCALAPPDATA||tmpdir(),'EspaLearn','pruebas-mapa'));
const browser=process.env.MAQUETA_BROWSER||'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const profile=await mkdtemp(path.join(tmpdir(),'espalearn-mapa-'));
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
let processBrowser,ws,seq=0,checks=0;const pending=new Map(),errors=[],requests=[];
function send(method,params={}){return new Promise((resolve,reject)=>{const id=++seq;const timer=setTimeout(()=>{pending.delete(id);reject(Error('Timeout CDP: '+method));},20000);pending.set(id,{resolve,reject,timer});ws.send(JSON.stringify({id,method,params}));});}
async function evaluate(expression){const r=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true,userGesture:true});if(r.exceptionDetails)throw Error(JSON.stringify(r.exceptionDetails));return r.result.value;}
function check(value,message){assert.ok(value,message);checks++;console.log('OK:',message);}
async function shot(name){await sleep(150);const r=await send('Page.captureScreenshot',{format:'png',captureBeyondViewport:false});await writeFile(path.join(output,name+'.png'),Buffer.from(r.data,'base64'));}
async function images(){return evaluate('Promise.all([...document.images].map(i=>i.complete?Promise.resolve(i.naturalWidth>0):new Promise(r=>{i.onload=()=>r(true);i.onerror=()=>r(false)})))');}
try{
 await mkdir(output,{recursive:true});
 processBrowser=spawn(browser,['--headless=new','--no-first-run','--no-default-browser-check','--disable-background-networking','--disable-component-update','--remote-debugging-port=0','--user-data-dir='+profile,'about:blank'],{stdio:'ignore'});
 let port;
 for(let i=0;i<100;i++){try{port=(await readFile(path.join(profile,'DevToolsActivePort'),'utf8')).split('\n')[0];break;}catch{await sleep(100);}}
 if(!port)throw Error('No se inició el navegador de pruebas');
 const targets=await (await fetch('http://127.0.0.1:'+port+'/json/list')).json();const target=targets.find(t=>t.type==='page');
 ws=new WebSocket(target.webSocketDebuggerUrl);await new Promise((r,j)=>{ws.addEventListener('open',r,{once:true});ws.addEventListener('error',j,{once:true});});
 ws.addEventListener('message',event=>{const m=JSON.parse(event.data);if(m.id){const p=pending.get(m.id);if(p){clearTimeout(p.timer);pending.delete(m.id);m.error?p.reject(Error(JSON.stringify(m.error))):p.resolve(m.result);}}else if(m.method==='Runtime.exceptionThrown')errors.push(m.params.exceptionDetails);else if(m.method==='Network.requestWillBeSent')requests.push(m.params.request.url);});
 await send('Page.enable');await send('Runtime.enable');await send('Network.enable');
 await send('Emulation.setDeviceMetricsOverride',{width:390,height:844,deviceScaleFactor:1,mobile:true});
 await send('Page.navigate',{url:pathToFileURL(path.join(root,'docs/maquetas/mapa-recorridos.html')).href});
 for(let i=0;i<100;i++){if(await evaluate('document.readyState==="complete" && document.querySelectorAll(".node").length===50'))break;await sleep(50);}
 await evaluate('new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)))');
 check(await evaluate('document.querySelectorAll(".node").length===50 && !document.querySelector("[data-block=\\\"51\\\"]")'),'50 nodos, sin nodo 51');
 check(await evaluate('$("progress").getAttribute("aria-valuenow")==="6" && model.completed===2'),'cobertura ficticia coherente con dos bloques completados');
 check(await evaluate('(()=>{let a=document.querySelector(".node.active").getBoundingClientRect(),b=$("map-scroll").getBoundingClientRect();return a.top>=b.top&&a.bottom<=b.bottom})()'),'bloque actual visible al abrir');
 check(await evaluate('document.documentElement.scrollWidth<=innerWidth'),'sin desbordamiento horizontal a 390px');
 await shot('01-mapa');
 await evaluate('$("main-action").click()');
 check(await evaluate('$("sheet").open && $("sheet-title").textContent==="Bloque 3" && document.querySelectorAll(".word").length===3'),'ficha del bloque activo con tres palabras');
 check((await images()).every(Boolean),'PNG locales cargados sin conexión');
 check(await evaluate('(()=>{let s=$("sheet").getBoundingClientRect(),p=$("phone").getBoundingClientRect();return Math.abs(s.bottom-Math.min(p.bottom-8,innerHeight-8))<2})()'),'ficha anclada al borde inferior del teléfono');
 await shot('02-ficha');
 const original=await evaluate('JSON.stringify(model)');
 await evaluate('$("continue-stage").click();$("keep-route").click();$("main-action").click()');
 check(await evaluate('JSON.stringify(model)')===original,'continuar/volver no simulan guardado ni cambian el trío');
 await evaluate('$("close-sheet").click();document.querySelector("[data-block=\\\"4\\\"]").click()');
 check(await evaluate('$("sheet-badge").textContent==="Por descubrir" && !document.querySelector(".word-grid")'),'nodo futuro sin palabras asignadas');
 check(await evaluate('JSON.stringify(model)')===original,'consultar un candado no cambia el estado');
 await evaluate('$("close-sheet").click();document.querySelector("[data-block=\\\"2\\\"]").click()');
 check(await evaluate('document.querySelectorAll(".stage-icon.done").length===3 && !document.querySelector("#continue-stage")'),'completado consultable, sin repetición anticipada');
 await evaluate('scenario("available");$("main-action").click()');
 check(await evaluate('model.assigned.length===0 && !document.querySelector(".word-grid")'),'abrir un disponible no asigna el trío ficticio');
 await shot('03-disponible');
 await evaluate('$("simulate-start").click()');
 const assigned=await evaluate('JSON.stringify(model.assigned)');
 check(await evaluate('model.active && model.stages===0 && model.assigned.length===3'),'inicio simulado sólo después de acción explícita');
 await evaluate('$("keep-route").click();$("main-action").click()');
 check(await evaluate('JSON.stringify(model.assigned)')===assigned,'trío ficticio estable al reabrir');
 await send('Input.dispatchKeyEvent',{type:'keyDown',key:'Escape',code:'Escape',windowsVirtualKeyCode:27});
 await send('Input.dispatchKeyEvent',{type:'keyUp',key:'Escape',code:'Escape',windowsVirtualKeyCode:27});
 check(await evaluate('!$("sheet").open'),'Escape cierra la ficha');
 await evaluate('scenario("complete");$("main-action").click()');
 check(await evaluate('$("sheet-title").textContent==="Repaso libre" && $("progress").getAttribute("aria-valuenow")==="150" && document.querySelectorAll(".node").length===50'),'repaso separado: 150/150 y sin nodo 51');
 await evaluate('$("simulate-review").click()');
 check(await evaluate('model.completed===50 && !model.active'),'el repaso de maqueta no suma ni guarda');
 await evaluate('$("toast").hidden=true');await shot('04-repaso');
 await evaluate('scenario("active");$("about-button").click()');
 check(await evaluate('$("sheet-content").textContent.includes("CC BY-SA 4.0") && $("sheet-content").textContent.includes("Miriam Vollmeier")'),'atribución y licencia consultables');
 await evaluate('$("close-sheet").click();$("toast").hidden=true');
 for(const [width,height] of [[360,640],[844,390]]){
  await send('Emulation.setDeviceMetricsOverride',{width,height,deviceScaleFactor:1,mobile:true});await evaluate('centerCurrent();$("main-action").click()');
  check(await evaluate('document.documentElement.scrollWidth<=innerWidth'),'sin desbordamiento horizontal '+width+'x'+height);
  check(await evaluate('(()=>{let r=$("sheet").getBoundingClientRect();return r.left>=0&&r.right<=innerWidth+1&&r.top>=0&&r.bottom<=innerHeight+1})()'),'ficha contenida en pantalla '+width+'x'+height);
  await evaluate('$("close-sheet").click()');
 }
 await send('Emulation.setDeviceMetricsOverride',{width:1280,height:980,deviceScaleFactor:1,mobile:false});await evaluate('scenario("active")');await sleep(150);await shot('05-escritorio');
 check(errors.length===0,'sin excepciones JavaScript');
 check(requests.every(u=>!/^https?:/i.test(u)),'ninguna petición HTTP de la maqueta');
 await writeFile(path.join(output,'resultado.json'),JSON.stringify({checks,errors,peticiones:requests,scope:'Sólo maqueta HTML offline; no prueba Android, Spring ni historial real.'},null,2));
 console.log('Comprobaciones:',checks,'· Capturas:',output);
}finally{
 if(ws&&ws.readyState===WebSocket.OPEN){try{await send('Browser.close');}catch{}ws.close();}
 if(processBrowser&&processBrowser.exitCode===null){await sleep(700);if(processBrowser.exitCode===null)processBrowser.kill();}
 for(let i=0;i<15;i++){try{await rm(profile,{recursive:true,force:true});break;}catch{await sleep(200);}}
}
