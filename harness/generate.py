#!/usr/bin/env python3
import json, os, re, time, pathlib, sys, threading
from concurrent.futures import ThreadPoolExecutor, as_completed

import requests

ROOT = pathlib.Path(__file__).resolve().parent.parent
CFG = json.loads((ROOT / "config.json").read_text(encoding="utf-8"))
STRATS = json.loads((ROOT / "prompts/strategies.json").read_text(encoding="utf-8"))
COMMON = (ROOT / "prompts/task_common.txt").read_text(encoding="utf-8")
SYSTEM = (ROOT / "prompts/system.txt").read_text(encoding="utf-8").strip()
USAGE_LOCK = threading.Lock()


def source_text() -> str:
    d = ROOT / "project/src/main/java/net/mooctest"
    files = sorted(d.glob("*.java"))
    return "\n\n".join(f"// ===== {f.name} =====\n" + f.read_text(encoding="utf-8") for f in files)


def build_prompt(cond: str) -> str:
    return (COMMON.replace("{{STRATEGY}}", STRATS[cond]["text"])
                  .replace("{{SOURCE}}", source_text()))


def extract_java(text: str) -> str:
    blocks = re.findall(r"```(?:java)?\s*\n(.*?)```", text, re.S)
    if blocks:
        for b in blocks:
            if "class ExpTest" in b:
                return b.strip()
        return max(blocks, key=len).strip()
    return text.strip()


def call(prompt: str, model: str):
    url = CFG["api"]["base_url"].rstrip("/") + "/v1/messages"
    payload = {
        "model": model,
        "max_tokens": CFG["api"]["max_tokens"],
        "temperature": CFG["api"]["temperature"],
        "system": SYSTEM,
        "messages": [{"role": "user", "content": prompt}],
    }
    headers = {"anthropic-version": "2023-06-01", "content-type": "application/json"}
    key = os.environ.get(CFG["api"].get("api_key_env", "DEEPSEEK_API_KEY"))
    if key:
        headers["x-api-key"] = key
    return requests.post(url, headers=headers, json=payload, timeout=CFG["api"]["timeout"])


def gen_one(cond: str, rep: int, prompt: str, strict: bool = False):
    rid = f"{cond}_r{rep}"
    out = ROOT / "tests" / f"{rid}.java"
    if out.exists() and out.stat().st_size > 50:
        return f"[gen] skip {rid}"
    (ROOT / "raw" / f"{rid}.prompt.txt").write_text(prompt, encoding="utf-8")

    models = [CFG["api"]["model"]]
    if not strict:
        models += CFG["api"].get("fallback_models", [])
    data = None
    used_model = None
    err = ""
    for model in models:
        for attempt in range(1, 5):
            try:
                r = call(prompt, model)
            except Exception as e:
                err = f"{type(e).__name__}: {e}"
                time.sleep(5 * attempt)
                continue
            if r.status_code == 200:
                candidate = r.json()
                text = "".join(b.get("text", "") for b in candidate.get("content", [])
                               if b.get("type") == "text")
                code = extract_java(text)
                if "class ExpTest" in code and len(code) > 200:
                    data, used_model = candidate, model
                    break
                err = f"invalid code: {len(code)} chars, stop={candidate.get('stop_reason')}"
                time.sleep(2)
                continue
            err = f"HTTP {r.status_code}: {r.text[:300]}"
            if r.status_code in (401, 403, 408, 409, 429, 500, 502, 503, 504):
                time.sleep(5 * attempt)
                continue
            break
        if data:
            break

    if not data:
        (ROOT / "raw" / f"{rid}.error.txt").write_text(err, encoding="utf-8")
        return f"[gen] FAIL {rid}: {err[:200]}"

    out.write_text(code + "\n", encoding="utf-8")
    (ROOT / "raw" / f"{rid}.response.json").write_text(
        json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    u = data.get("usage", {})
    rec = {
        "run_id": rid,
        "model_requested": used_model,
        "model_returned": data.get("model"),
        "input_tokens": u.get("input_tokens"),
        "output_tokens": u.get("output_tokens"),
        "cache_read_input_tokens": u.get("cache_read_input_tokens"),
        "cache_creation_input_tokens": u.get("cache_creation_input_tokens"),
        "thinking_tokens": u.get("output_tokens_details", {}).get("thinking_tokens"),
        "stop_reason": data.get("stop_reason"),
        "max_tokens": CFG["api"]["max_tokens"],
        "temperature": CFG["api"]["temperature"],
    }
    with USAGE_LOCK:
        with (ROOT / "raw" / "usage.jsonl").open("a", encoding="utf-8") as f:
            f.write(json.dumps(rec, ensure_ascii=False) + "\n")
    return (f"[gen] ok {rid} model={used_model} in={u.get('input_tokens')} "
            f"cache={u.get('cache_read_input_tokens')} out={u.get('output_tokens')} "
            f"think={rec['thinking_tokens']} chars={len(code)}")


def main() -> None:
    args = sys.argv[1:]
    strict = "--strict" in args
    wanted = {a for a in args if re.fullmatch(r"[a-z_]+_r\d+", a)}
    prompts = {c: build_prompt(c) for c in CFG["conditions"]}
    jobs = [(c, r) for c in CFG["conditions"] for r in range(1, CFG["repeats"] + 1)]
    if wanted:
        jobs = [j for j in jobs if f"{j[0]}_r{j[1]}" in wanted]
    failures = []
    with ThreadPoolExecutor(max_workers=CFG.get("workers", 1)) as ex:
        futs = [ex.submit(gen_one, c, r, prompts[c], strict) for c, r in jobs]
        for f in as_completed(futs):
            line = f.result()
            print(line, flush=True)
            if "FAIL" in line:
                failures.append(line)
    print("[gen] done", flush=True)
    if failures:
        sys.exit(1)


if __name__ == "__main__":
    main()
