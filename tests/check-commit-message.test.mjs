import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdtempSync, mkdirSync, readFileSync, rmSync, symlinkSync, writeFileSync } from "node:fs";
import { dirname, join, relative, resolve } from "node:path";
import { tmpdir } from "node:os";
import { fileURLToPath } from "node:url";
import test from "node:test";
import { checkRange, getMrRange, main, validateSubject } from "../scripts/check-commit-message.mjs";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const SCRIPT = join(ROOT, "scripts/check-commit-message.mjs");
const SUBJECT = "feat(common): 接入提交信息的 MR 格式校验（NO-RM）";
const LEGACY_SUBJECT = "[common][REQ][NO-RM] 保留已推送的旧格式提交";

test("接受新格式并解析用户给出的 Redmine 示例", () => {
    assert.deepEqual(validateSubject("fix(common): 修复结论合并大科室全选卡死（Redmine #25057）"), {
        valid: true, environment: "common", type: "BUG", issue: "25057", description: "修复结论合并大科室全选卡死",
    });
    assert.deepEqual(validateSubject(SUBJECT), {
        valid: true, environment: "common", type: "REQ", issue: null, description: "接入提交信息的 MR 格式校验",
    });
});
test("新格式支持 common、show 和其它明确环境，有单和无单均可统计", () => {
    for (const environment of ["common", "show", "hospital-a", "301"]) {
        for (const [type, normalized] of [["fix", "BUG"], ["feat", "REQ"]]) {
            for (const [marker, issue] of [["Redmine #9", "9"], ["NO-RM", null]]) {
                assert.deepEqual(validateSubject(`${type}(${environment}): 修复或增加具体功能（${marker}）`), {
                    valid: true, environment, type: normalized, issue, description: "修复或增加具体功能",
                });
            }
        }
    }
});
test("新旧格式输出相同统计字段，迁移不要求改写历史", () => {
    assert.deepEqual(validateSubject("fix(show): 修复分页查询异常（Redmine #24932）"), validateSubject("[show][BUG][RM-24932] 修复分页查询异常"));
    assert.equal(validateSubject(LEGACY_SUBJECT).valid, true);
});
test("新格式拒绝错误字段、标点、工单、空描述、占位描述和控制字符", () => {
    for (const subject of [
        "fix(common): 修复分页异常", "fix: 修复分页异常（NO-RM）", "chore(common): 调整分页配置（NO-RM）",
        "FIX(common): 修复分页异常（NO-RM）", "fix(COMMON): 修复分页异常（NO-RM）", "fix(common+show): 修复分页异常（NO-RM）",
        "fix(a--b): 修复分页异常（NO-RM）", "fix(common)：修复分页异常（NO-RM）", "fix(common):修复分页异常（NO-RM）",
        "fix(common): 修复分页异常(Redmine #9)", "fix(common): 修复分页异常（redmine #9）", "fix(common): 修复分页异常（RM-9）",
        "fix(common): 修复分页异常（Redmine #0）", "fix(common): 修复分页异常（Redmine #01）", "fix(common): 修复分页异常（Redmine #-1）",
        "fix(common): 修复分页异常（Redmine #1, #2）", "fix(common): 修复分页异常（no-rm）", "fix(common): （NO-RM）",
        "fix(common):    （NO-RM）", "fix(common): 修复分页异常 （NO-RM）", "fix(common): 修复分页异常（NO-RM）多余尾部",
        "fix(common): 更新代码（NO-RM）", "fix(common): 修复（Redmine #9）", "fix(common): 修复\t分页异常（NO-RM）",
    ]) assert.equal(validateSubject(subject).valid, false, subject);
});

test("已知环境和其它明确环境均可按格式提交", () => {
    for (const subject of [SUBJECT, "[show][BUG][RM-24932] 修复分页查询异常", "[hospital-a][REQ][NO-RM] 新增医院展示入口", "[301][BUG][RM-9] 修复日期转换异常"]) {
        assert.equal(validateSubject(subject).valid, true, subject);
    }
});
test("返回可供统计的环境、类型、工单和描述", () => {
    assert.deepEqual(validateSubject("[show][BUG][RM-24932] 修复分页查询异常"), { valid: true, environment: "show", type: "BUG", issue: "24932", description: "修复分页查询异常" });
    assert.equal(validateSubject(SUBJECT).issue, null);
});
test("拒绝缺字段、错误大小写、组合环境、错误工单和占位描述", () => {
    for (const subject of ["更新代码", "[common][BUG] 修复分页异常", "[COMMON][BUG][NO-RM] 修复分页异常", "[common+show][BUG][NO-RM] 修复分页异常", "[a--b][BUG][NO-RM] 修复分页异常", "[common][bug][NO-RM] 修复分页异常", "[common][BUG][RM-0] 修复分页异常", "[common][BUG][RM-01] 修复分页异常", "[show][REQ][NO-RM] ", "[show][REQ][NO-RM] 更新代码", "fix(common): [RM-123] 修复分页异常", "[common][BUG][NO-RM] 修复\t分页异常"]) {
        assert.equal(validateSubject(subject).valid, false, subject);
    }
});
test("MR 缺目标、浅克隆、缺真实源 SHA 或 fork 均失败，不能空放行", () => {
    const sha = "a".repeat(40);
    const env = { CI_PIPELINE_SOURCE: "merge_request_event", CI_MERGE_REQUEST_TARGET_BRANCH_NAME: "main", CI_COMMIT_SHA: sha };
    assert.throws(() => getMrRange({}, () => "false"));
    assert.throws(() => getMrRange({ ...env, CI_MERGE_REQUEST_TARGET_BRANCH_NAME: "" }, () => "false"));
    assert.throws(() => getMrRange(env, () => "true"));
    assert.throws(() => getMrRange({ ...env, CI_MERGE_REQUEST_EVENT_TYPE: "merged_result" }, () => "false"));
    assert.throws(() => getMrRange({ ...env, CI_MERGE_REQUEST_SOURCE_PROJECT_ID: "1", CI_MERGE_REQUEST_PROJECT_ID: "2" }, () => "false"));
});
test("标准 MR 与 merged-result/merge-train 均选实际源 SHA，目标分支不写死", () => {
    for (const event of ["detached", "merged_result", "merge_train"]) {
        const calls = [];
        const result = getMrRange({ CI_PIPELINE_SOURCE: "merge_request_event", CI_MERGE_REQUEST_TARGET_BRANCH_NAME: "演示分支", CI_COMMIT_SHA: "b".repeat(40), CI_MERGE_REQUEST_SOURCE_BRANCH_SHA: "a".repeat(40), CI_MERGE_REQUEST_EVENT_TYPE: event }, (args) => { calls.push(args); return args.includes("--is-shallow-repository") ? "false\n" : ""; });
        assert.equal(result.head, (event === "detached" ? "b" : "a").repeat(40));
        assert.equal(result.targetBranch, "演示分支");
        assert.deepEqual(calls.at(-1), ["fetch", "--filter=blob:none", "--no-tags", "origin", "+refs/heads/演示分支:refs/ci/commit-message-target"]);
    }
});
test("参数错误与错误报告返回非零，不能冒充格式检查通过", () => {
    const saved = [];
    const deps = { write() {}, error() {}, save: (...args) => saved.push(args) };
    assert.equal(main(["--help"], deps), 0);
    assert.equal(main(["--base", "main"], deps), 2);
    assert.equal(main(["--report", "result.json"], { ...deps, env: {} }), 2);
    assert.equal(JSON.parse(saved[0][1]).status, "error");
});

test("真实 Git 范围及 CLI 验收", async (t) => {
    const parent = join(tmpdir(), "hlzj-commit-message-tests");
    mkdirSync(parent, { recursive: true });
    const directory = mkdtempSync(join(parent, "commit-message-test-"));
    const repo = join(directory, "repo");
    const bare = join(directory, "remote.git");
    mkdirSync(repo);
    const git = (...args) => execFileSync("git", args, { cwd: repo, encoding: "utf8", stdio: ["ignore", "pipe", "pipe"] }).trim();
    const run = (args, options) => execFileSync("git", args, { cwd: repo, encoding: "utf8", timeout: options?.timeout || 30_000, stdio: ["ignore", "pipe", "pipe"] });
    const commit = (subject, text = "value\n") => { writeFileSync(join(repo, "data.txt"), text); git("add", "data.txt"); git("commit", "-m", subject); return git("rev-parse", "HEAD"); };
    try {
        git("init", "-b", "main"); git("config", "commit.gpgsign", "false"); git("config", "core.hooksPath", join(directory, "no-hooks")); git("config", "user.name", "CI Test"); git("config", "user.email", "ci-test@example.invalid");
        git("-c", "init.defaultBranch=main", "init", "--bare", bare);
        const baseline = commit("历史主线提交不符合新格式");
        git("remote", "add", "origin", bare); git("push", "-u", "origin", "main");
        git("switch", "-c", "feature/format");
        const invalid = commit("更新代码", "bad\n");
        const valid = commit(SUBJECT, "fixed\n");
        const legacy = commit(LEGACY_SUBJECT, "compatible\n");
        await t.test("排除已有主线历史，并检查全部新增提交而不是只看最后一条", () => {
            const report = checkRange({ base: baseline, head: legacy }, { run });
            assert.equal(report.checked, 3); assert.equal(report.failed, 1);
            assert.equal(report.records[0].sha, invalid);
            assert.equal(report.records[1].sha, valid);
            assert.equal(report.records[1].type, "REQ");
            assert.equal(report.records[2].sha, legacy);
            assert.equal(report.records[2].type, "REQ");
        });
        await t.test("CLI 失败时生成包含 SHA、原文和原因的报告", () => {
            const reportPath = join(directory, "report.json");
            const result = spawnSync(process.execPath, [SCRIPT, "--base", baseline, "--head", valid, "--report", reportPath], { cwd: repo, encoding: "utf8", windowsHide: true });
            assert.equal(result.status, 1, result.stderr);
            const report = JSON.parse(readFileSync(reportPath, "utf8"));
            assert.equal(report.failed, 1); assert.match(result.stderr, new RegExp(invalid.slice(0, 12)));
        });
        await t.test("MR 模式 fetch 实际目标，随后检查真实源提交", () => {
            const range = getMrRange({ CI_PIPELINE_SOURCE: "merge_request_event", CI_MERGE_REQUEST_TARGET_BRANCH_NAME: "main", CI_COMMIT_SHA: valid }, run);
            assert.equal(checkRange(range, { run }).failed, 1);
        });
        await t.test("通过符号链接或 Windows junction 启动也必须执行校验", () => {
            const linkedScripts = join(directory, "linked-scripts");
            symlinkSync(dirname(SCRIPT), linkedScripts, process.platform === "win32" ? "junction" : "dir");
            const report = join(directory, "linked-report.json");
            const result = spawnSync(process.execPath, [join(linkedScripts, "check-commit-message.mjs"), "--base", baseline, "--head", valid, "--report", report], { cwd: repo, encoding: "utf8", windowsHide: true });
            assert.equal(result.status, 1, result.stderr);
            assert.equal(JSON.parse(readFileSync(report, "utf8")).failed, 1);
        });

        await t.test("空范围和不存在的引用都失败", () => {
            assert.throws(() => checkRange({ base: baseline, head: baseline }, { run }));
            assert.throws(() => checkRange({ base: "missing-ref", head: valid }, { run }));
        });
        await t.test("只校验首行，正文中的普通说明不改变结果", () => {
            const message = `${SUBJECT}\n\n正文允许普通说明，不需要重复标记。`;
            const head = commit(message, "with body\n");
            assert.equal(checkRange({ base: valid, head }, { run }).failed, 0);
        });
        await t.test("目标已包含中间提交时，不要求再次修正其历史 message", () => {
            assert.equal(checkRange({ base: invalid, head: valid }, { run }).failed, 0);
        });
        await t.test("源分支 merge commit 不会被静默跳过", () => {
            git("switch", "-c", "other", baseline);
            writeFileSync(join(repo, "other.txt"), "other\n"); git("add", "other.txt"); git("commit", "-m", "[show][REQ][NO-RM] 新增另一个演示入口");
            git("switch", "feature/format"); git("merge", "--no-ff", "other", "-m", "Merge branch other");
            const report = checkRange({ base: valid, head: "HEAD" }, { run });
            assert.ok(report.records.some((item) => item.subject === "Merge branch other" && !item.valid));
        });
    } finally {
        const child = relative(parent, directory);
        assert.ok(child.startsWith("commit-message-test-") && dirname(directory) === parent);
        rmSync(directory, { recursive: true, force: true, maxRetries: 10, retryDelay: 200 });
    }
});
