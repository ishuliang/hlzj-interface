#!/usr/bin/env node

// Canonical source: hlzj_tool/scripts/check-commit-message.mjs.
// Copy this dependency-free file unchanged into each business repository.
import { spawnSync } from "node:child_process";
import { realpathSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import { fileURLToPath } from "node:url";

export const SUBJECT_PATTERN = /^(fix|feat)\(([a-z0-9]+(?:-[a-z0-9]+)*)\): (\S(?:.*\S)?)（(?:Redmine #([1-9][0-9]*)|NO-RM)）$/u;
const LEGACY_SUBJECT_PATTERN = /^\[([a-z0-9]+(?:-[a-z0-9]+)*)\]\[(BUG|REQ)\]\[(RM-[1-9][0-9]*|NO-RM)\] (\S.*)$/u;
const SHA_PATTERN = /^(?:[0-9a-f]{40}|[0-9a-f]{64})$/u;
const PLACEHOLDER = /^(?:修改|更新|修复|修改代码|更新代码|fix|update|todo|tbd)[\s.!。！]*$/iu;
const FORMAT = "fix(环境): 具体问题描述（Redmine #正整数）；需求用 feat，无工单用（NO-RM）";

export function validateSubject(subject) {
    const match = SUBJECT_PATTERN.exec(subject);
    // Already-pushed bracketed commits remain valid during the format migration.
    const legacy = match ? null : LEGACY_SUBJECT_PATTERN.exec(subject);
    if ((!match && !legacy) || /[\u0000-\u001f\u007f]/u.test(subject)) {
        return { valid: false, reason: `首行格式错误；应为 ${FORMAT}` };
    }
    // Keep the existing report schema and BUG/REQ grouping for both syntaxes.
    const parsed = match ? {
        environment: match[2],
        type: match[1] === "fix" ? "BUG" : "REQ",
        issue: match[4] ?? null,
        description: match[3],
    } : {
        environment: legacy[1],
        type: legacy[2],
        issue: legacy[3] === "NO-RM" ? null : legacy[3].slice(3),
        description: legacy[4],
    };
    if (PLACEHOLDER.test(parsed.description.trim())) {
        return { valid: false, reason: "描述不能使用修改、更新代码等占位内容" };
    }
    return { valid: true, ...parsed };
}

export function runGit(args, { cwd = process.cwd(), timeout = 30_000 } = {}) {
    const result = spawnSync("git", args, {
        cwd, encoding: "utf8", timeout,
        maxBuffer: 32 * 1024 * 1024,
        windowsHide: true,
    });
    if (result.error) throw new Error(`Git ${args[0]} 执行失败：${result.error.code || result.error.message}`);
    if (result.status !== 0) {
        // Never echo an authenticated remote URL or the Git credential-helper output.
        const diagnostic = String(result.stderr || "").replace(/(https?:\/\/)[^\s/@]+@/giu, "$1[redacted]@").trim();
        const reason = result.signal ? `signal ${result.signal}` : String(result.status);
        throw new Error(`Git ${args[0]} 失败（${reason}）：${diagnostic}`);
    }
    return result.stdout;
}

function resolveCommit(reference, run) {
    const value = run(["rev-parse", "--verify", "--end-of-options", `${reference}^{commit}`]).trim();
    if (!SHA_PATTERN.test(value)) throw new Error("无法解析为完整的 Git commit SHA");
    return value;
}

export function getMrRange(env = process.env, run = runGit) {
    if (env.CI_PIPELINE_SOURCE !== "merge_request_event") {
        throw new Error("CI 模式只接受 merge_request_event；本地检查请同时指定 --base 和 --head");
    }
    if (env.CI_MERGE_REQUEST_SOURCE_PROJECT_ID && env.CI_MERGE_REQUEST_PROJECT_ID
        && env.CI_MERGE_REQUEST_SOURCE_PROJECT_ID !== env.CI_MERGE_REQUEST_PROJECT_ID) {
        throw new Error("当前接入支持同仓库 MR；fork MR 请由维护者迁入本仓开发分支后校验");
    }
    const target = env.CI_MERGE_REQUEST_TARGET_BRANCH_NAME;
    if (!target) throw new Error("缺少 MR 目标分支，不能回退到默认主线或 HEAD~1");
    run(["check-ref-format", `refs/heads/${target}`]);
    const event = env.CI_MERGE_REQUEST_EVENT_TYPE || "detached";
    let source;
    if (event === "detached") source = env.CI_COMMIT_SHA;
    else if (event === "merged_result" || event === "merge_train") source = env.CI_MERGE_REQUEST_SOURCE_BRANCH_SHA;
    else throw new Error(`不支持的 MR 流水线类型：${event}`);
    if (!SHA_PATTERN.test(source || "")) throw new Error("缺少实际源分支 SHA，不能拿临时合并提交代替");
    if (run(["rev-parse", "--is-shallow-repository"]).trim() !== "false") {
        throw new Error("需要完整提交历史，请在该 job 设置 GIT_DEPTH: 0");
    }
    const targetRef = "refs/ci/commit-message-target";
    run(["fetch", "--filter=blob:none", "--no-tags", "origin", `+refs/heads/${target}:${targetRef}`], { timeout: 120_000 });
    return { base: targetRef, head: source, targetBranch: target };
}

export function checkRange({ base, head }, { run = runGit } = {}) {
    const baseSha = resolveCommit(base, run);
    const headSha = resolveCommit(head, run);
    if (!run(["merge-base", baseSha, headSha]).trim()) throw new Error("源分支和目标分支没有共同祖先");
    const commits = run(["rev-list", "--reverse", headSha, `^${baseSha}`]).trim().split(/\r?\n/u).filter(Boolean);
    if (!commits.length) throw new Error("待合入提交数为 0，不能以空检查冒充通过");
    const records = commits.map((sha) => {
        const subject = run(["show", "-s", "--format=%B", sha]).split(/\r?\n/u)[0];
        return { sha, subject, ...validateSubject(subject) };
    });
    const invalid = records.filter((item) => !item.valid);
    return { schemaVersion: 1, status: invalid.length ? "failed" : "passed", baseSha, headSha, checked: records.length, failed: invalid.length, records };
}

function parseArgs(args) {
    const options = {};
    for (let index = 0; index < args.length; index += 1) {
        const name = args[index];
        if (name === "--help" || name === "-h") { options.help = true; continue; }
        if (!["--base", "--head", "--report"].includes(name) || Object.hasOwn(options, name.slice(2))) {
            throw new Error(`未知或重复参数：${name}`);
        }
        const value = args[++index];
        if (!value || value.startsWith("--")) throw new Error(`${name} 缺少参数值`);
        options[name.slice(2)] = value;
    }
    if (Boolean(options.base) !== Boolean(options.head)) throw new Error("--base 和 --head 必须同时提供");
    return options;
}

export function main(args = process.argv.slice(2), {
    env = process.env, run = runGit, write = console.log, error = console.error, save = writeFileSync,
} = {}) {
    let options;
    try {
        options = parseArgs(args);
        if (options.help) {
            write("用法：node scripts/check-commit-message.mjs [--base <ref> --head <ref>] [--report <json路径>]");
            return 0;
        }
        const range = options.base ? { base: options.base, head: options.head } : getMrRange(env, run);
        const report = checkRange(range, { run });
        if (range.targetBranch) report.targetBranch = range.targetBranch;
        if (options.report) save(resolve(options.report), `${JSON.stringify(report, null, 2)}\n`, "utf8");
        for (const item of report.records) {
            if (!item.valid) error(`FAIL ${item.sha.slice(0, 12)} ${JSON.stringify(item.subject)}\n  ${item.reason}`);
        }
        write(`提交信息校验：检查 ${report.checked} 条，失败 ${report.failed} 条。`);
        if (report.failed) error(`正确格式：${FORMAT}`);
        return report.failed ? 1 : 0;
    } catch (failure) {
        const message = failure instanceof Error ? failure.message : String(failure);
        error(`提交信息校验执行失败：${message}`);
        if (options?.report) {
            try { save(resolve(options.report), `${JSON.stringify({ schemaVersion: 1, status: "error", error: message }, null, 2)}\n`, "utf8"); }
            catch { error("无法保存校验错误报告"); }
        }
        return 2;
    }
}

function comparablePath(path) {
    const normalized = realpathSync(resolve(path)).normalize("NFC");
    return process.platform === "win32" ? normalized.toLowerCase() : normalized;
}

export function isMainModule(moduleUrl, argvPath) {
    if (!argvPath) return false;
    try {
        return comparablePath(fileURLToPath(moduleUrl)) === comparablePath(argvPath);
    } catch {
        // A path-resolution error must execute the checker and fail, never skip it.
        return true;
    }
}

if (isMainModule(import.meta.url, process.argv[1])) {
    process.exitCode = main();
}
