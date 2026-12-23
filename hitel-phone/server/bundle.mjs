import { build } from 'esbuild';
import { readFileSync, copyFileSync } from 'node:fs';
import { parse } from 'acorn';
import { full } from 'acorn-walk';

const optional = ['@nestjs/microservices', '@nestjs/microservices/microservices-module', '@nestjs/platform-fastify', 'class-transformer/storage', 'bufferutil', 'utf-8-validate', '@fastify/static', '@fastify/view'];

// 앱용 Node(nodejs-mobile)는 ICU 없이 빌드되어 \p{...} 정규식을 문법 오류로 거부한다.
// Express 의 주소 해석기가 경로 변수 이름을 검사할 때만 쓰므로 같은 뜻의 문자 범위로 바꾼다.
const noIcu = {
  name: 'no-icu',
  setup(b) {
    b.onLoad({ filter: /path-to-regexp[\\/]dist[\\/]index\.js$/ }, (a) => ({
      contents: readFileSync(a.path, 'utf8').replaceAll('\\p{ID_Start}', 'A-Za-z\\u00aa-\\uffff').replaceAll('\\p{ID_Continue}', '0-9A-Za-z\\u00aa-\\uffff'),
    }));
  },
};
await build({ entryPoints: ['dist/main.js'], bundle: true, platform: 'node', target: 'node18', outfile: 'out/server.js', external: optional, keepNames: true, minifySyntax: true, legalComments: 'eof', logLevel: 'warning', plugins: [noIcu] });
copyFileSync('boot.js', 'out/boot.js');

const src = readFileSync('out/server.js', 'utf8');
const bad = [];
full(parse(src, { ecmaVersion: 'latest', sourceType: 'script', allowHashBang: true }), (n) => {
  if (n.type === 'Literal' && n.regex && (/\\[pP]\{/.test(n.regex.pattern) || n.regex.flags.includes('v'))) bad.push('정규식 ' + n.raw);
  // boot.js 가 DateTimeFormat, NumberFormat 만 채워 준다. 다른 Intl 기능이 들어오면 막는다.
  if (n.type === 'MemberExpression' && n.object.name === 'Intl' && !['DateTimeFormat', 'NumberFormat'].includes(n.property.name)) bad.push('Intl.' + n.property.name + ' @' + n.start);
  if (n.type === 'NewExpression' && n.callee.name === 'TextDecoder' && n.arguments.length > 1) bad.push('TextDecoder 옵션 @' + n.start);
});
if (bad.length) { console.error('ICU 없는 Node 에서 실패할 코드:\n' + bad.join('\n')); process.exit(1); }
console.log('ICU 의존 코드 없음');
