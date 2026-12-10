import { decryptEnvelope, encryptEnvelope } from './crypto';
export const operations = [
    { label: '按条件查询体检号', path: '/kangping/test/queryReportNo', sample: { pageNum: 1, pageSize: 10 } },
    { label: '查询体检明细', path: '/kangping/test/dataEntry', sample: { pageNum: 1, pageSize: 10, patientCodes: [] } },
    { label: '查询人员信息', path: '/kangping/test/userInfo', sample: { pageNum: 1, pageSize: 10 } }
];
const timeoutMs = 20000;
function apiUrl(base, path) {
    const origin = new URL(base);
    if (origin.protocol !== 'https:' && origin.hostname !== 'localhost' && origin.hostname !== '127.0.0.1')
        throw new Error('API 基地址必须使用 HTTPS（本机 localhost 除外）');
    if (origin.username || origin.password || origin.search || origin.hash || origin.pathname !== '/')
        throw new Error('API 基地址只允许协议、主机和端口');
    return new URL(path, origin.origin).toString();
}
async function request(url, init) {
    const controller = new AbortController(), timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
        return await fetch(url, { ...init, signal: controller.signal });
    }
    finally {
        clearTimeout(timer);
    }
}
export async function getToken(base, id, secret) {
    const response = await request(apiUrl(base, '/api/auth/token'), { method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'application/json' }, body: JSON.stringify({ grant_type: 'client_credentials', client_id: id, client_secret: secret }) });
    const raw = await response.text();
    let body;
    try {
        body = raw ? JSON.parse(raw) : null;
    }
    catch {
        body = { message: raw || '服务器返回非 JSON 响应' };
    }
    if (!response.ok)
        throw new Error(`${response.status} ${body?.message || body?.error_description || body?.code || 'Token 请求失败'}`);
    return body;
}
export async function callOperation(base, path, token, key, json) {
    const envelope = encryptEnvelope(key, json);
    const response = await request(apiUrl(base, path), { method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json', Accept: 'application/json' }, body: JSON.stringify(envelope) });
    const raw = await response.text();
    let body = null;
    try {
        body = raw ? JSON.parse(raw) : null;
    }
    catch {
        body = { raw };
    }
    if (body && typeof body === 'object' && 'ciphertext' in body && 'tag' in body) {
        try {
            body = JSON.parse(decryptEnvelope(key, body));
        }
        catch (error) {
            throw new Error(`HTTP ${response.status}，响应解密失败：${error.message}`);
        }
    }
    else if (response.ok)
        throw new Error('服务端响应不是有效的 SM4-GCM 信封');
    if (!response.ok) {
        const code = body?.code;
        const hint = code === 'INSUFFICIENT_AUTHORITY' ? '权限不足' : code === 'REPLAY_DETECTED' ? '请求被判定为重放' : code === 'REQUEST_EXPIRED' ? '请求超出时间窗' : code ? `服务端拒绝（${code}）` : '请求失败';
        throw new Error(`HTTP ${response.status}：${hint}${body?.message ? `，${body.message}` : ''}`);
    }
    return { envelope, raw, body };
}
