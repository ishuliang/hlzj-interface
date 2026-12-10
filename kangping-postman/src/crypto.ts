export interface Envelope { version: string; alg: string; timestamp: string; nonce: string; ciphertext: string; tag: string }

export function encryptEnvelope(keyHex: string, json: string, timestamp = String(Date.now()), nonce?: Uint8Array): Envelope {
  if (!/^[0-9a-fA-F]{32}$/.test(keyHex)) throw new Error('SM4 密钥必须是 32 位十六进制字符')
  JSON.parse(json); if (nonce && nonce.length !== 12) throw new Error('nonce 长度必须为 12 字节'); throw new Error('当前构建未包含已验证的 SM4-GCM 实现，拒绝发送请求')
}

export function decryptEnvelope(keyHex: string, envelope: Envelope): string {
  if (!/^[0-9a-fA-F]{32}$/.test(keyHex)) throw new Error('SM4 密钥必须是 32 位十六进制字符')
  if (envelope.version !== '1' || envelope.alg !== 'SM4-GCM') throw new Error('响应信封版本或算法不支持')
  throw new Error('当前构建未包含已验证的 SM4-GCM 实现，拒绝处理响应')
}
