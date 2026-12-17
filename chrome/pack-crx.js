// Pacchettizza l'estensione in .crx (CRX3) firmato con chiave locale.
// Uso: node pack-crx.js <zip> <out.crx> <key.pem>
const fs = require('fs'), crypto = require('crypto');
const [zipPath, outPath, keyPath] = process.argv.slice(2);
if (!fs.existsSync(keyPath)) {
  const { privateKey } = crypto.generateKeyPairSync('rsa', { modulusLength: 2048 });
  fs.writeFileSync(keyPath, privateKey.export({ type: 'pkcs8', format: 'pem' }), { mode: 0o600 });
}
const privateKey = crypto.createPrivateKey(fs.readFileSync(keyPath));
const publicKeyDer = crypto.createPublicKey(privateKey).export({ type: 'spki', format: 'der' });
const zip = fs.readFileSync(zipPath);
const crxId = crypto.createHash('sha256').update(publicKeyDer).digest().subarray(0, 16);

function varint(n) { const b=[]; do { let x=n&0x7f; n>>>=7; if(n) x|=0x80; b.push(x);} while(n); return Buffer.from(b); }
function field(num, buf) { return Buffer.concat([varint((num<<3)|2), varint(buf.length), buf]); }

const signedHeaderData = field(1, crxId); // SignedData { crx_id }
const toSign = Buffer.concat([
  Buffer.from('CRX3 SignedData\0'),
  (()=>{const b=Buffer.alloc(4); b.writeUInt32LE(signedHeaderData.length); return b;})(),
  signedHeaderData, zip
]);
const signature = crypto.sign('sha256', toSign, { key: privateKey, padding: crypto.constants.RSA_PKCS1_PADDING });
const proof = Buffer.concat([field(1, publicKeyDer), field(2, signature)]);
const header = Buffer.concat([field(2, proof), field(10000, signedHeaderData)]);
const out = Buffer.concat([
  Buffer.from('Cr24'), (()=>{const b=Buffer.alloc(4); b.writeUInt32LE(3); return b;})(),
  (()=>{const b=Buffer.alloc(4); b.writeUInt32LE(header.length); return b;})(),
  header, zip
]);
fs.writeFileSync(outPath, out);
const id = [...crxId].map(b => 'abcdefghijklmnop'[b>>4] + 'abcdefghijklmnop'[b&15]).join('');
console.log('CRX ok', out.length, 'byte, id', id);
