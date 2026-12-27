// Drives the real window on Windows: Google's real adb first, then the pretend TV. node window.js <exe> <folder of the fake adb>
const {chromium} = require('playwright-core'), {spawn, execSync} = require('child_process'), fs = require('fs'), os = require('os'), path = require('path');
const [exe, fake] = process.argv.slice(2).map(p => path.resolve(p));
const wait = ms => new Promise(f => setTimeout(f, ms));
const must = (ok, what) => { console.log((ok ? 'ok    ' : 'FAIL  ') + what); if (!ok) process.exitCode = 1; };
const key = path.join(os.homedir(), '.android', 'adbkey');
const shot = name => execSync(`powershell -NoProfile -Command "Add-Type -A System.Windows.Forms,System.Drawing;$s=[Windows.Forms.Screen]::PrimaryScreen.Bounds;$b=New-Object Drawing.Bitmap $s.Width,$s.Height;[Drawing.Graphics]::FromImage($b).CopyFromScreen(0,0,0,0,$b.Size);$b.Save('${name}.png')"`);
(async () => {
  console.log('adb key before:', fs.existsSync(key));
  const app = spawn(exe, [], {env: {...process.env, WEBVIEW2_ADDITIONAL_BROWSER_ARGUMENTS: '--remote-debugging-port=9222'}});
  let closed = false; app.on('exit', c => { closed = true; console.log('closed with', c); }); app.on('error', e => console.log('did not start:', e.message));
  let b; for (let i = 0; i < 40 && !b; i++) { await wait(500); b = await chromium.connectOverCDP('http://127.0.0.1:9222').catch(() => null); }
  if (!b) {
    shot('no-window');
    console.log(execSync(`powershell -NoProfile -Command "Get-Process motekey*,msedgewebview2 -EA 0 | Format-Table Id,ProcessName,MainWindowTitle -Auto | Out-String -Width 200; Get-CimInstance Win32_Process -Filter \\"name='msedgewebview2.exe'\\" | Select -First 1 -Expand CommandLine; Get-NetTCPConnection -LocalPort 9222 -EA 0 | Out-String; Get-WinEvent -LogName Application -MaxEvents 8 | Format-List ProviderName,Message | Out-String -Width 300"`).toString());
    throw new Error('no window');
  }
  const p = b.contexts()[0].pages()[0]; p.on('pageerror', e => must(false, 'page error: ' + e.message));
  const h1 = t => p.waitForFunction(t => document.querySelector('#t h1').textContent === t, t, {timeout: 60000});
  await h1('Put motekey on your TV'); await wait(2500); shot('1-start');
  console.log('window', await p.evaluate(() => innerWidth + 'x' + innerHeight + ' at ' + devicePixelRatio), '| needs', await p.evaluate(() => document.documentElement.scrollHeight));
  must(await p.locator('#ver').textContent() === '1.0', 'installer version'); console.log('motekey', await p.locator('#app').textContent());
  await p.click('text=Start'); await p.click('text=Done');
  await p.waitForFunction(() => /Looking/.test(document.getElementById('w').textContent) || document.querySelector('.tag'), null, {timeout: 60000});
  must(await p.locator('.tag').count() === 0, "Google's tools are here and their server runs"); shot('2-looking');
  const dir = path.join(os.tmpdir(), 'motekey-installer-' + app.pid), tools = path.join(dir, 'tv', 'platform-tools');
  console.log(execSync(`"${path.join(tools, 'adb.exe')}" version`).toString().split('\n')[1]); console.log('adb key while open:', fs.existsSync(key));
  await p.click('text=Type the address instead', {timeout: 30000}); await p.fill('#ip', 'tv'); await p.fill('#tvport', '1'); await p.click('text=Connect');
  await p.waitForFunction(() => document.getElementById('no').textContent); must(true, 'a wrong address is refused');
  execSync('taskkill /F /IM adb.exe'); await wait(1000); fs.cpSync(fake, tools, {recursive: true}); fs.writeFileSync(path.join(tools, 'scenario.txt'), '');
  await p.fill('#ip', '192.168.0.24'); await p.fill('#tvport', '37045'); await p.click('text=Connect'); await h1('Type the code from your TV');
  await p.fill('#pairing', '482913'); await p.fill('#pairport', '41235'); shot('3-code'); await p.click('#a .go');
  await h1('motekey is on your TV').catch(async () => { shot('stuck'); must(false, 'stopped at: ' + await p.locator('main').innerText()); }); must(!process.exitCode, 'installed on the pretend TV'); shot('4-installed');
  await p.click('text=Turn them off'); await h1('All done'); must(true, 'turned off'); await p.click('#a .go');
  for (let i = 0; i < 40 && !closed; i++) await wait(250);
  must(closed, 'the window closes'); must(!fs.existsSync(dir), 'its folder is gone'); console.log('adb key after:', fs.existsSync(key));
  must(!/adb\.exe/.test(execSync('tasklist').toString()), 'no adb is left running'); process.exit();
})().catch(e => { console.log('FAIL ', e.message); try { shot('error'); } catch {} process.exit(1); });
