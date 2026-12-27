// Serveur relais du multijoueur de Magic MineDiscover.
// Il garde la liste des parties ouvertes et fait passer les messages entre les joueurs d'une meme partie.
// Aucune dependance : seulement Node.js. Lancer avec "node server.js" (port : variable PORT, 10000 par defaut).
'use strict';
const http = require('http');
const crypto = require('crypto');

const PORT = parseInt(process.env.PORT || '10000', 10);
const MAX_PLAYERS = 4, MAX_ROOMS = 200, MAX_CLIENTS = 400, MAX_FRAME = 64 * 1024, MAX_PER_SECOND = 120;
const BAD = ['merde', 'putain', 'pute', 'salope', 'connard', 'encule', 'nique', 'pd', 'fuck', 'shit', 'bitch', 'nazi', 'hitler', 'nigg', 'porn', 'sex'];

const rooms = new Map();   // code -> {code, name, diff, realm, ver, started, slots: [client|null x4], host}
let clients = 0;

function clean(s, max, fallback) {
  s = String(s || '').replace(/[^\p{L}\p{N} _\-]/gu, '').replace(/\s+/g, ' ').trim().slice(0, max);
  const flat = s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z]/g, '');
  if (!s || BAD.some(w => flat.includes(w))) return fallback;
  return s;
}

function code() {
  const A = 'ABCDEFGHJKLMNPQRSTUVWXYZ';
  for (;;) {
    let c = '';
    for (let i = 0; i < 4; i++) c += A[crypto.randomInt(A.length)];
    if (!rooms.has(c)) return c;
  }
}

// ---- trames WebSocket (RFC 6455), version minimale
function frame(op, data) {
  const n = data.length;
  let head;
  if (n < 126) head = Buffer.from([0x80 | op, n]);
  else if (n < 65536) { head = Buffer.alloc(4); head[0] = 0x80 | op; head[1] = 126; head.writeUInt16BE(n, 2); }
  else { head = Buffer.alloc(10); head[0] = 0x80 | op; head[1] = 127; head.writeUInt32BE(0, 2); head.writeUInt32BE(n, 6); }
  return Buffer.concat([head, data]);
}
function sendText(c, s) { if (!c.dead) c.sock.write(frame(1, Buffer.from(s, 'utf8'))); }
function sendBin(c, b) { if (!c.dead) c.sock.write(frame(2, b)); }
function drop(c) {
  if (c.dead) return;
  c.dead = true;
  clients--;
  leave(c, true);
  c.sock.destroy();
}

function roomState(r) {
  for (let i = 0; i < MAX_PLAYERS; i++) {
    const c = r.slots[i];
    if (!c) continue;
    sendText(c, ['ROOM', r.code, i, r.host, r.diff, r.realm, r.started ? 1 : 0, r.name].concat(r.slots.map(x => x ? x.pseudo : '')).join('\t'));
  }
}

function leave(c, quiet) {
  const r = c.room;
  if (!r) return;
  c.room = null;
  const slot = r.slots.indexOf(c);
  if (slot >= 0) r.slots[slot] = null;
  if (slot === r.host || r.slots.every(x => !x)) {
    // l'hote est parti : la partie se ferme pour tout le monde
    rooms.delete(r.code);
    for (const x of r.slots) if (x) { x.room = null; sendText(x, 'ERR\tclosed'); }
  } else {
    roomState(r);
  }
  if (!quiet) sendText(c, 'LEFT');
}

function onText(c, s) {
  const p = s.split('\t');
  switch (p[0]) {
    case 'HELLO':
      c.ver = clean(p[1], 8, '0');
      c.pseudo = clean(p[2], 12, 'Mage');
      sendText(c, 'HELLO\t' + c.pseudo);
      break;
    case 'PING':
      sendText(c, 'PONG');
      break;
    case 'LIST': {
      const out = [];
      for (const r of rooms.values()) {
        const n = r.slots.filter(x => x).length;
        if (!r.started && r.pub && r.ver === c.ver && n < MAX_PLAYERS) out.push([r.code, r.name, n, r.diff, r.realm].join('\t'));
        if (out.length >= 30) break;
      }
      sendText(c, 'ROOMS\t' + out.length + (out.length ? '\n' + out.join('\n') : ''));
      break;
    }
    case 'CREATE': {
      if (!c.ver) return sendText(c, 'ERR\thello');
      if (c.room) leave(c, true);
      if (rooms.size >= MAX_ROOMS) return sendText(c, 'ERR\tfull');
      const r = { code: code(), name: clean(p[1], 18, 'Partie de ' + c.pseudo), diff: Math.max(0, Math.min(2, parseInt(p[2], 10) || 0)),
        realm: Math.max(0, Math.min(9, parseInt(p[3], 10) || 0)), pub: p[4] !== '0', ver: c.ver, started: false, slots: [c, null, null, null], host: 0 };
      rooms.set(r.code, r);
      c.room = r;
      roomState(r);
      break;
    }
    case 'JOIN': {
      if (!c.ver) return sendText(c, 'ERR\thello');
      const r = rooms.get(String(p[1] || '').toUpperCase());
      if (!r) return sendText(c, 'ERR\tnoroom');
      if (r.ver !== c.ver) return sendText(c, 'ERR\tversion');
      if (r.started) return sendText(c, 'ERR\tstarted');
      const slot = r.slots.indexOf(null);
      if (slot < 0) return sendText(c, 'ERR\troomfull');
      if (c.room) leave(c, true);
      r.slots[slot] = c;
      c.room = r;
      roomState(r);
      break;
    }
    case 'SET': {
      const r = c.room;
      if (!r || r.slots[r.host] !== c || r.started) return;
      r.diff = Math.max(0, Math.min(2, parseInt(p[1], 10) || 0));
      r.realm = Math.max(0, Math.min(9, parseInt(p[2], 10) || 0));
      roomState(r);
      break;
    }
    case 'START': {
      const r = c.room;
      if (!r || r.slots[r.host] !== c) return;
      r.started = true;
      roomState(r);
      break;
    }
    case 'LEAVE':
      leave(c, false);
      break;
    default:
      break;
  }
}

function onBin(c, b) {
  const r = c.room;
  if (!r) return;
  const slot = r.slots.indexOf(c);
  if (slot === r.host) {
    for (let i = 0; i < MAX_PLAYERS; i++) if (i !== slot && r.slots[i]) sendBin(r.slots[i], b);
  } else if (r.slots[r.host]) {
    sendBin(r.slots[r.host], Buffer.concat([Buffer.from([slot]), b]));
  }
}

function onData(c, chunk) {
  c.buf = c.buf.length ? Buffer.concat([c.buf, chunk]) : chunk;
  for (;;) {
    const b = c.buf;
    if (b.length < 2) return;
    const op = b[0] & 15, fin = b[0] & 0x80, masked = b[1] & 0x80;
    let n = b[1] & 127, off = 2;
    if (n === 126) { if (b.length < 4) return; n = b.readUInt16BE(2); off = 4; }
    else if (n === 127) { if (b.length < 10) return; n = b.readUInt32BE(2) * 4294967296 + b.readUInt32BE(6); off = 10; }
    if (!masked || n > MAX_FRAME) return drop(c);
    if (b.length < off + 4 + n) return;
    const mask = b.subarray(off, off + 4), data = Buffer.from(b.subarray(off + 4, off + 4 + n));
    for (let i = 0; i < n; i++) data[i] ^= mask[i & 3];
    c.buf = b.subarray(off + 4 + n);
    const now = Date.now();
    if (now - c.t0 > 1000) { c.t0 = now; c.count = 0; }
    if (++c.count > MAX_PER_SECOND) return drop(c);
    c.alive = true;
    if (op === 8) return drop(c);
    if (op === 9) { c.sock.write(frame(10, data)); continue; }
    if (op === 10) continue;
    if (op === 0) {
      // suite d'un message decoupe
      c.part = Buffer.concat([c.part, data]);
      if (c.part.length > MAX_FRAME) return drop(c);
      if (fin) { const full = c.part; c.part = Buffer.alloc(0); c.partOp === 1 ? onText(c, full.toString('utf8')) : onBin(c, full); }
      continue;
    }
    if (!fin) { c.part = data; c.partOp = op; continue; }
    if (op === 1) onText(c, data.toString('utf8'));
    else if (op === 2) onBin(c, data);
  }
}

const server = http.createServer((req, res) => {
  res.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'no-store' });
  res.end('Magic MineDiscover : serveur multijoueur en marche\nparties ouvertes : ' + rooms.size + '\njoueurs connectes : ' + clients + '\n');
});

server.on('upgrade', (req, sock) => {
  const key = req.headers['sec-websocket-key'];
  if (!key || clients >= MAX_CLIENTS) return sock.destroy();
  const accept = crypto.createHash('sha1').update(key + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').digest('base64');
  sock.write('HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ' + accept + '\r\n\r\n');
  sock.setNoDelay(true);
  const c = { sock, buf: Buffer.alloc(0), part: Buffer.alloc(0), partOp: 1, room: null, pseudo: 'Mage', ver: '', dead: false, alive: true, t0: Date.now(), count: 0 };
  clients++;
  sock.on('data', d => { try { onData(c, d); } catch (e) { drop(c); } });
  sock.on('end', () => drop(c));
  sock.on('close', () => drop(c));
  sock.on('error', () => drop(c));
  c.timer = setInterval(() => {
    if (c.dead) return clearInterval(c.timer);
    if (!c.alive) return drop(c);
    c.alive = false;
    c.sock.write(frame(9, Buffer.alloc(0)));
  }, 25000);
});

server.listen(PORT, () => console.log('relais en ecoute sur le port ' + PORT));
