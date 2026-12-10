<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { callOperation, getToken, operations } from './api'

const base = ref(window.location.origin), clientId = ref(''), clientSecret = ref(''), key = ref('')
const byteLength = (value: string) => new TextEncoder().encode(value).length
const token = ref(''), tokenType = ref(''), expiresIn = ref<number | null>(null), expiresAt = ref('')
const selected = ref(0), input = ref(JSON.stringify(operations[0].sample, null, 2))
const result = ref(''), envelope = ref(''), raw = ref(''), busy = ref(false), error = ref(''), notice = ref('')
const showToken = ref(false), tokenError = ref(''), jsonError = computed(() => { try { JSON.parse(input.value); return '' } catch (e) { return (e as Error).message } })
watch(selected, index => { input.value = JSON.stringify(operations[index].sample, null, 2); result.value = ''; envelope.value = ''; raw.value = '' })
let expiresTimer: number | undefined
async function obtainToken() {
  error.value = ''; notice.value = ''; busy.value = true
  try { const data = await getToken(base.value, clientId.value, clientSecret.value); token.value = data.access_token; tokenType.value = data.token_type || 'Bearer'; expiresIn.value = data.expires_in ?? null; expiresAt.value = data.expires_at_local || data.expires_at || ''; notice.value = 'Token 已获取'; window.clearInterval(expiresTimer); if (expiresIn.value && expiresIn.value > 0) expiresTimer = window.setTimeout(() => { token.value = ''; error.value = 'Token 已到期，请重新获取' }, expiresIn.value * 1000) } catch (e) { token.value = ''; error.value = (e as Error).message; tokenError.value = '获取失败' } finally { busy.value = false }
}
async function invoke() {
  error.value = ''; notice.value = ''; result.value = ''; raw.value = ''; envelope.value = ''
  if (!token.value) { error.value = '请先获取 Token'; return }
  if (!/^[0-9a-fA-F]{32}$/.test(key.value)) { error.value = 'SM4 密钥必须是 32 位十六进制字符'; return }
  try { JSON.parse(input.value) } catch { error.value = '请求 JSON 格式不正确'; return }
  busy.value = true
  try { const response = await callOperation(base.value, operations[selected.value].path, token.value, key.value, input.value); envelope.value = JSON.stringify(response.envelope, null, 2); raw.value = response.raw; result.value = JSON.stringify(response.body, null, 2); notice.value = '调用成功' } catch (e) { error.value = (e as Error).name === 'AbortError' ? '请求超时' : (e as Error).message } finally { busy.value = false }
}
async function copyToken() { try { await navigator.clipboard.writeText(token.value); notice.value = 'Token 已复制' } catch { error.value = '复制失败，请检查浏览器权限' } }
function clearSession() { clientId.value = ''; clientSecret.value = ''; key.value = ''; token.value = ''; tokenType.value = ''; expiresIn.value = null; expiresAt.value = ''; input.value = ''; result.value = ''; envelope.value = ''; raw.value = ''; error.value = ''; notice.value = '会话数据已清除'; window.clearTimeout(expiresTimer) }
function formatJson() { try { input.value = JSON.stringify(JSON.parse(input.value), null, 2); error.value = '' } catch { error.value = '请求 JSON 格式不正确' } }
onBeforeUnmount(clearSession)
</script>

<template>
  <main class="shell">
    <header class="topbar"><div><p class="eyebrow">SHIJITAN · INTEGRATION</p><h1>康平接口联调台</h1></div><div class="top-actions"><span class="status"><i :class="token ? 'online' : ''"></i>{{ token ? 'Token 已就绪' : '未连接' }}</span><button class="quiet" @click="clearSession">清除会话</button></div></header>
    <div class="workspace">
      <aside class="panel connection"><div class="section-head"><span class="step">01</span><div><h2>连接与凭据</h2><p>凭据仅驻留在当前页面内存</p></div></div>
        <label>API 基地址<input v-model.trim="base" type="url" autocomplete="url" placeholder="https://联调服务地址"></label>
        <label>Client ID<input v-model.trim="clientId" autocomplete="off" placeholder="client_id"></label>
        <label>Client Secret<input v-model="clientSecret" type="password" autocomplete="new-password" placeholder="输入客户端密钥"></label>
        <label>mainExam 入站 SM4 密钥<input v-model.trim="key" type="password" autocomplete="off" spellcheck="false" placeholder="32 位十六进制字符"><small>使用 shijitan-dev 对应配置，16 字节</small></label>
        <button class="primary full" :disabled="busy || !base || !clientId || !clientSecret" @click="obtainToken">{{ busy ? '处理中…' : '获取 Token' }}</button>
        <div v-if="token" class="token-card"><div class="token-meta"><span>{{ tokenType }}</span><span v-if="expiresIn !== null">{{ expiresIn }} 秒</span></div><p>{{ expiresAt || '有效期由服务端返回' }}</p><div class="token-value"><code>{{ showToken ? token : '•'.repeat(32) }}</code><button class="icon-button" :aria-label="showToken ? '隐藏 Token' : '显示 Token'" @click="showToken = !showToken">{{ showToken ? '隐藏' : '显示' }}</button><button class="icon-button" @click="copyToken">复制</button></div></div>
        <div class="call-info"><span class="pulse"></span><span>业务方向<strong>浏览器 → mainExam 入站</strong></span><span class="mono">SM4-GCM</span></div>
      </aside>
      <section class="panel work"><div class="section-head"><span class="step">02</span><div><h2>业务请求</h2><p>选择已登记的康平接口并编辑 JSON 参数</p></div></div>
        <label>接口操作<select v-model.number="selected"><option v-for="(op, index) in operations" :key="op.path" :value="index">{{ op.label }} · {{ op.path }}</option></select></label>
        <div class="editor-head"><span>请求 JSON</span><div><span class="path mono">POST {{ operations[selected].path }}</span><button class="text-button" @click="formatJson">格式化</button><button class="text-button" @click="input = ''">清空</button></div></div>
        <textarea v-model="input" class="json-editor" aria-label="请求 JSON 参数" spellcheck="false"></textarea><div class="editor-foot"><span :class="jsonError ? 'invalid' : 'valid'">{{ jsonError ? `JSON 错误 · ${jsonError}` : 'JSON 格式有效' }}</span><span>{{ byteLength(input) }} bytes</span></div>
        <details class="preview"><summary>加密请求预览</summary><pre>{{ key && !jsonError ? '点击发送后生成随机 nonce 与时间戳' : '填写有效 JSON 与密钥后可发送' }}</pre></details>
        <div class="send-row"><span>Bearer Token + mainExam 信封</span><button class="primary send" :disabled="busy || !!jsonError || !input.trim()" @click="invoke">{{ busy ? '正在调用…' : '加密并发送' }}<span>↗</span></button></div>
        <div v-if="error" class="feedback failure" role="alert">{{ error }}</div><div v-if="notice" class="feedback success" role="status">{{ notice }}</div>
        <section class="result"><div class="result-title"><h3>业务响应</h3><span v-if="result" class="success-label">已解密</span></div><pre>{{ result || '响应结果将在这里显示' }}</pre><details v-if="envelope"><summary>请求信封</summary><pre>{{ envelope }}</pre></details><details v-if="raw"><summary>原始响应</summary><pre>{{ raw }}</pre></details></section>
      </section>
    </div><footer>仅用于隔离的 shijitan-dev 联调环境 <span>不保存会话数据</span></footer>
  </main>
</template>
