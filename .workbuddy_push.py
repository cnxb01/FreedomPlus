import base64, json, os, sys, urllib.request, urllib.error

TOKEN = os.environ.get("GH_TOKEN", "")
REPO = "cnxb01/FreedomPlus"
BRANCH = "main"

def api(method, url, data=None):
    req = urllib.request.Request(url, method=method)
    req.add_header("Authorization", "Bearer " + TOKEN)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    body = None
    if data is not None:
        body = json.dumps(data).encode("utf-8")
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, body) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        print("HTTPError", e.code, e.read().decode("utf-8")[:500])
        return None

base = r"C:\Users\JUN\WorkBuddy\2026-12-31-20-58-13\FreedomPlus\"
files = [
    "core/src/main/java/io/github/fplus/core/hook/HMainActivity.kt",
    "core/src/main/java/io/github/fplus/core/hook/HVideoViewHolder.kt",
]

commit_msg = "fix: 修复首页复制链接下载提示\u201c未获取到基本信息\u201d\n\n抖音 41.x 起宿主不再调用 getAweme()，getAweme hook 不再触发，\nHVideoViewHolder.aweme 恒为 null。改从 bind(Aweme) 参数同步当前视频信息，\n并给 HMainActivity 复制链接下载增加 HVerticalViewPager.currentAweme 兜底。"

for path in files:
    with open(base + path.replace("/", "\\"), "r", encoding="utf-8") as f:
        content = f.read()
    b64 = base64.b64encode(content.encode("utf-8")).decode("utf-8")
    cur = api("GET", f"https://api.github.com/repos/{REPO}/contents/{path}?ref={BRANCH}")
    sha = cur.get("sha") if cur else None
    payload = {"message": commit_msg, "content": b64, "branch": BRANCH}
    if sha:
        payload["sha"] = sha
    result = api("PUT", f"https://api.github.com/repos/{REPO}/contents/{path}", payload)
    if result:
        print("OK", path, "->", result.get("commit", {}).get("sha", "")[:8])
    else:
        print("FAIL", path)
