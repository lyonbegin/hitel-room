// 앱 안의 Node 가 처음 실행하는 파일. 오류를 파일에 남긴 뒤 서버 본체를 불러온다.
// server.js 가 문법 오류로 거부되는 경우까지 기록하려고 따로 둔다.
var fs = require('fs'), path = require('path');
var file = process.env.HITEL_NODE_LOG, size = 0;
function put(s) { try { if (file && size < 400000) { s = String(s); size += s.length; fs.appendFileSync(file, s); } } catch (e) {} }
function now() { return new Date().toISOString().slice(11, 19); }
if (file) [process.stdout, process.stderr].forEach(function (o) {
  o.write = function (c, e, cb) { put(typeof c === 'string' ? c : Buffer.from(c).toString()); var f = typeof e === 'function' ? e : cb; if (f) process.nextTick(f); return true; };
});
put(now() + ' node ' + process.version + ' ' + process.arch + ' icu=' + (process.versions.icu || 'none') + ' ' + ['PORT', 'ENGINE_PORT', 'ENGINE_SECRET', 'NODE_ENV'].map(function (k) { return k + '=' + (process.env[k] ? 'ok' : 'MISSING'); }).join(' ') + '\n');
function die(kind) { return function (e) { put(now() + ' ' + kind + ' ' + ((e && e.stack) || e) + '\n'); process.exit(1); }; }
// 이 Node 에는 국제화(Intl)가 없다. NestJS 로그의 시각 표시에 필요한 만큼만 채운다.
if (typeof Intl === 'undefined') {
  var DTF = function () { if (!(this instanceof DTF)) return new DTF(); };
  DTF.prototype.format = function (d) { return new Date(d === undefined ? Date.now() : d).toISOString().replace('T', ' ').slice(0, 19); };
  DTF.prototype.formatToParts = function (d) { return [{ type: 'literal', value: this.format(d) }]; };
  DTF.prototype.resolvedOptions = function () { return { locale: 'en-US', timeZone: 'UTC' }; };
  var NF = function () { if (!(this instanceof NF)) return new NF(); };
  NF.prototype.format = function (n) { return String(n); };
  globalThis.Intl = { DateTimeFormat: DTF, NumberFormat: NF };
}
process.on('uncaughtException', die('uncaught'));
process.on('unhandledRejection', die('unhandled'));
process.on('exit', function (c) { put(now() + ' exit ' + c + '\n'); });
try { require(path.join(__dirname, 'server.js')); } catch (e) { die('load')(e); }
