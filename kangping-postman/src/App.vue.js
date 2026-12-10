import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { callOperation, getToken, operations } from './api';
const base = ref(window.location.origin), clientId = ref(''), clientSecret = ref(''), key = ref('');
const byteLength = (value) => new TextEncoder().encode(value).length;
const token = ref(''), tokenType = ref(''), expiresIn = ref(null), expiresAt = ref('');
const selected = ref(0), input = ref(JSON.stringify(operations[0].sample, null, 2));
const result = ref(''), envelope = ref(''), raw = ref(''), busy = ref(false), error = ref(''), notice = ref('');
const showToken = ref(false), tokenError = ref(''), jsonError = computed(() => { try {
    JSON.parse(input.value);
    return '';
}
catch (e) {
    return e.message;
} });
watch(selected, index => { input.value = JSON.stringify(operations[index].sample, null, 2); result.value = ''; envelope.value = ''; raw.value = ''; });
let expiresTimer;
async function obtainToken() {
    error.value = '';
    notice.value = '';
    busy.value = true;
    try {
        const data = await getToken(base.value, clientId.value, clientSecret.value);
        token.value = data.access_token;
        tokenType.value = data.token_type || 'Bearer';
        expiresIn.value = data.expires_in ?? null;
        expiresAt.value = data.expires_at_local || data.expires_at || '';
        notice.value = 'Token 已获取';
        window.clearInterval(expiresTimer);
        if (expiresIn.value && expiresIn.value > 0)
            expiresTimer = window.setTimeout(() => { token.value = ''; error.value = 'Token 已到期，请重新获取'; }, expiresIn.value * 1000);
    }
    catch (e) {
        token.value = '';
        error.value = e.message;
        tokenError.value = '获取失败';
    }
    finally {
        busy.value = false;
    }
}
async function invoke() {
    error.value = '';
    notice.value = '';
    result.value = '';
    raw.value = '';
    envelope.value = '';
    if (!token.value) {
        error.value = '请先获取 Token';
        return;
    }
    if (!/^[0-9a-fA-F]{32}$/.test(key.value)) {
        error.value = 'SM4 密钥必须是 32 位十六进制字符';
        return;
    }
    try {
        JSON.parse(input.value);
    }
    catch {
        error.value = '请求 JSON 格式不正确';
        return;
    }
    busy.value = true;
    try {
        const response = await callOperation(base.value, operations[selected.value].path, token.value, key.value, input.value);
        envelope.value = JSON.stringify(response.envelope, null, 2);
        raw.value = response.raw;
        result.value = JSON.stringify(response.body, null, 2);
        notice.value = '调用成功';
    }
    catch (e) {
        error.value = e.name === 'AbortError' ? '请求超时' : e.message;
    }
    finally {
        busy.value = false;
    }
}
async function copyToken() { try {
    await navigator.clipboard.writeText(token.value);
    notice.value = 'Token 已复制';
}
catch {
    error.value = '复制失败，请检查浏览器权限';
} }
function clearSession() { clientId.value = ''; clientSecret.value = ''; key.value = ''; token.value = ''; tokenType.value = ''; expiresIn.value = null; expiresAt.value = ''; input.value = ''; result.value = ''; envelope.value = ''; raw.value = ''; error.value = ''; notice.value = '会话数据已清除'; window.clearTimeout(expiresTimer); }
function formatJson() { try {
    input.value = JSON.stringify(JSON.parse(input.value), null, 2);
    error.value = '';
}
catch {
    error.value = '请求 JSON 格式不正确';
} }
onBeforeUnmount(clearSession); /* PartiallyEnd: #3632/scriptSetup.vue */
function __VLS_template() {
    const __VLS_ctx = {};
    let __VLS_components;
    let __VLS_directives;
    __VLS_elementAsFunction(__VLS_intrinsicElements.main, __VLS_intrinsicElements.main)({
        ...{ class: ("shell") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.header, __VLS_intrinsicElements.header)({
        ...{ class: ("topbar") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.p, __VLS_intrinsicElements.p)({
        ...{ class: ("eyebrow") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.h1, __VLS_intrinsicElements.h1)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("top-actions") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("status") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.i, __VLS_intrinsicElements.i)({
        ...{ class: ((__VLS_ctx.token ? 'online' : '')) },
    });
    (__VLS_ctx.token ? 'Token 已就绪' : '未连接');
    __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
        ...{ onClick: (__VLS_ctx.clearSession) },
        ...{ class: ("quiet") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("workspace") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.aside, __VLS_intrinsicElements.aside)({
        ...{ class: ("panel connection") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("section-head") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("step") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.h2, __VLS_intrinsicElements.h2)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.p, __VLS_intrinsicElements.p)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.label, __VLS_intrinsicElements.label)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.input, __VLS_intrinsicElements.input)({
        type: ("url"),
        autocomplete: ("url"),
        placeholder: ("https://联调服务地址"),
    });
    (__VLS_ctx.base);
    __VLS_elementAsFunction(__VLS_intrinsicElements.label, __VLS_intrinsicElements.label)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.input, __VLS_intrinsicElements.input)({
        autocomplete: ("off"),
        placeholder: ("client_id"),
    });
    (__VLS_ctx.clientId);
    __VLS_elementAsFunction(__VLS_intrinsicElements.label, __VLS_intrinsicElements.label)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.input, __VLS_intrinsicElements.input)({
        type: ("password"),
        autocomplete: ("new-password"),
        placeholder: ("输入客户端密钥"),
    });
    (__VLS_ctx.clientSecret);
    __VLS_elementAsFunction(__VLS_intrinsicElements.label, __VLS_intrinsicElements.label)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.input, __VLS_intrinsicElements.input)({
        type: ("password"),
        autocomplete: ("off"),
        spellcheck: ("false"),
        placeholder: ("32 位十六进制字符"),
    });
    (__VLS_ctx.key);
    __VLS_elementAsFunction(__VLS_intrinsicElements.small, __VLS_intrinsicElements.small)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
        ...{ onClick: (__VLS_ctx.obtainToken) },
        ...{ class: ("primary full") },
        disabled: ((__VLS_ctx.busy || !__VLS_ctx.base || !__VLS_ctx.clientId || !__VLS_ctx.clientSecret)),
    });
    (__VLS_ctx.busy ? '处理中…' : '获取 Token');
    if (__VLS_ctx.token) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
            ...{ class: ("token-card") },
        });
        __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
            ...{ class: ("token-meta") },
        });
        __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
        (__VLS_ctx.tokenType);
        if (__VLS_ctx.expiresIn !== null) {
            __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
            (__VLS_ctx.expiresIn);
        }
        __VLS_elementAsFunction(__VLS_intrinsicElements.p, __VLS_intrinsicElements.p)({});
        (__VLS_ctx.expiresAt || '有效期由服务端返回');
        __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
            ...{ class: ("token-value") },
        });
        __VLS_elementAsFunction(__VLS_intrinsicElements.code, __VLS_intrinsicElements.code)({});
        (__VLS_ctx.showToken ? __VLS_ctx.token : '•'.repeat(32));
        __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
            ...{ onClick: (...[$event]) => {
                    if (!((__VLS_ctx.token)))
                        return;
                    __VLS_ctx.showToken = !__VLS_ctx.showToken;
                } },
            ...{ class: ("icon-button") },
            'aria-label': ((__VLS_ctx.showToken ? '隐藏 Token' : '显示 Token')),
        });
        (__VLS_ctx.showToken ? '隐藏' : '显示');
        __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
            ...{ onClick: (__VLS_ctx.copyToken) },
            ...{ class: ("icon-button") },
        });
    }
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("call-info") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("pulse") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.strong, __VLS_intrinsicElements.strong)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("mono") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.section, __VLS_intrinsicElements.section)({
        ...{ class: ("panel work") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("section-head") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("step") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.h2, __VLS_intrinsicElements.h2)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.p, __VLS_intrinsicElements.p)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.label, __VLS_intrinsicElements.label)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.select, __VLS_intrinsicElements.select)({
        value: ((__VLS_ctx.selected)),
        modelModifiers: { number: true, },
    });
    for (const [op, index] of __VLS_getVForSourceType((__VLS_ctx.operations))) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.option, __VLS_intrinsicElements.option)({
            key: ((op.path)),
            value: ((index)),
        });
        (op.label);
        (op.path);
    }
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("editor-head") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ("path mono") },
    });
    (__VLS_ctx.operations[__VLS_ctx.selected].path);
    __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
        ...{ onClick: (__VLS_ctx.formatJson) },
        ...{ class: ("text-button") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
        ...{ onClick: (...[$event]) => {
                __VLS_ctx.input = '';
            } },
        ...{ class: ("text-button") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.textarea, __VLS_intrinsicElements.textarea)({
        value: ((__VLS_ctx.input)),
        ...{ class: ("json-editor") },
        'aria-label': ("请求 JSON 参数"),
        spellcheck: ("false"),
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("editor-foot") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: ((__VLS_ctx.jsonError ? 'invalid' : 'valid')) },
    });
    (__VLS_ctx.jsonError ? `JSON 错误 · ${__VLS_ctx.jsonError}` : 'JSON 格式有效');
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    (__VLS_ctx.byteLength(__VLS_ctx.input));
    __VLS_elementAsFunction(__VLS_intrinsicElements.details, __VLS_intrinsicElements.details)({
        ...{ class: ("preview") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.summary, __VLS_intrinsicElements.summary)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.pre, __VLS_intrinsicElements.pre)({});
    (__VLS_ctx.key && !__VLS_ctx.jsonError ? '点击发送后生成随机 nonce 与时间戳' : '填写有效 JSON 与密钥后可发送');
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("send-row") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.button, __VLS_intrinsicElements.button)({
        ...{ onClick: (__VLS_ctx.invoke) },
        ...{ class: ("primary send") },
        disabled: ((__VLS_ctx.busy || !!__VLS_ctx.jsonError || !__VLS_ctx.input.trim())),
    });
    (__VLS_ctx.busy ? '正在调用…' : '加密并发送');
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    if (__VLS_ctx.error) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
            ...{ class: ("feedback failure") },
            role: ("alert"),
        });
        (__VLS_ctx.error);
    }
    if (__VLS_ctx.notice) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
            ...{ class: ("feedback success") },
            role: ("status"),
        });
        (__VLS_ctx.notice);
    }
    __VLS_elementAsFunction(__VLS_intrinsicElements.section, __VLS_intrinsicElements.section)({
        ...{ class: ("result") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: ("result-title") },
    });
    __VLS_elementAsFunction(__VLS_intrinsicElements.h3, __VLS_intrinsicElements.h3)({});
    if (__VLS_ctx.result) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
            ...{ class: ("success-label") },
        });
    }
    __VLS_elementAsFunction(__VLS_intrinsicElements.pre, __VLS_intrinsicElements.pre)({});
    (__VLS_ctx.result || '响应结果将在这里显示');
    if (__VLS_ctx.envelope) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.details, __VLS_intrinsicElements.details)({});
        __VLS_elementAsFunction(__VLS_intrinsicElements.summary, __VLS_intrinsicElements.summary)({});
        __VLS_elementAsFunction(__VLS_intrinsicElements.pre, __VLS_intrinsicElements.pre)({});
        (__VLS_ctx.envelope);
    }
    if (__VLS_ctx.raw) {
        __VLS_elementAsFunction(__VLS_intrinsicElements.details, __VLS_intrinsicElements.details)({});
        __VLS_elementAsFunction(__VLS_intrinsicElements.summary, __VLS_intrinsicElements.summary)({});
        __VLS_elementAsFunction(__VLS_intrinsicElements.pre, __VLS_intrinsicElements.pre)({});
        (__VLS_ctx.raw);
    }
    __VLS_elementAsFunction(__VLS_intrinsicElements.footer, __VLS_intrinsicElements.footer)({});
    __VLS_elementAsFunction(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    ['shell', 'topbar', 'eyebrow', 'top-actions', 'status', 'quiet', 'workspace', 'panel', 'connection', 'section-head', 'step', 'primary', 'full', 'token-card', 'token-meta', 'token-value', 'icon-button', 'icon-button', 'call-info', 'pulse', 'mono', 'panel', 'work', 'section-head', 'step', 'editor-head', 'path', 'mono', 'text-button', 'text-button', 'json-editor', 'editor-foot', 'preview', 'send-row', 'primary', 'send', 'feedback', 'failure', 'feedback', 'success', 'result', 'result-title', 'success-label',];
    var __VLS_slots;
    var $slots;
    let __VLS_inheritedAttrs;
    var $attrs;
    const __VLS_refs = {};
    var $refs;
    var $el;
    return {
        attrs: {},
        slots: __VLS_slots,
        refs: $refs,
        rootEl: $el,
    };
}
;
const __VLS_self = (await import('vue')).defineComponent({
    setup() {
        return {
            operations: operations,
            base: base,
            clientId: clientId,
            clientSecret: clientSecret,
            key: key,
            byteLength: byteLength,
            token: token,
            tokenType: tokenType,
            expiresIn: expiresIn,
            expiresAt: expiresAt,
            selected: selected,
            input: input,
            result: result,
            envelope: envelope,
            raw: raw,
            busy: busy,
            error: error,
            notice: notice,
            showToken: showToken,
            jsonError: jsonError,
            obtainToken: obtainToken,
            invoke: invoke,
            copyToken: copyToken,
            clearSession: clearSession,
            formatJson: formatJson,
        };
    },
});
export default (await import('vue')).defineComponent({
    setup() {
        return {};
    },
    __typeEl: {},
});
; /* PartiallyEnd: #4569/main.vue */
