#!/usr/bin/env python3
import csv, json, os, pathlib, re, shutil, subprocess, sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
PROJ = ROOT / "project"
TESTPKG = PROJ / "src/test/java/net/mooctest"
LOGS = ROOT / "results" / "logs"
RESULTS = ROOT / "results"
LOGS.mkdir(parents=True, exist_ok=True)
CFG = json.loads((ROOT / "config.json").read_text(encoding="utf-8"))


def tool_env():
    tools = ROOT.parent / "tools"
    jdk = sorted(tools.glob("jdk-17*"))[0]
    mvn = sorted(tools.glob("apache-maven-*"))[0]
    env = os.environ.copy()
    env["JAVA_HOME"] = str(jdk)
    env["PATH"] = str(jdk / "bin") + os.pathsep + str(mvn / "bin") + os.pathsep + env["PATH"]
    env["MAVEN_OPTS"] = "-Xmx1g"
    return env, mvn / "bin" / "mvn.cmd"


def run_mvn(args, log_path):
    env, mvn = tool_env()
    cmd = f'"{mvn}" ' + " ".join(args)
    p = subprocess.run(cmd, cwd=PROJ, env=env, shell=True,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                       text=True, encoding="utf-8", errors="replace", timeout=1800)
    log_path.write_text(p.stdout, encoding="utf-8")
    return p.returncode


def read_surefire():
    tests = failures = errors = skipped = 0
    for f in (PROJ / "target/surefire-reports").glob("TEST-*.xml"):
        try:
            r = ET.parse(f).getroot()
        except ET.ParseError:
            continue
        tests += int(r.get("tests", 0))
        failures += int(r.get("failures", 0))
        errors += int(r.get("errors", 0))
        skipped += int(r.get("skipped", 0))
    return tests, failures, errors, skipped


def failing_method_names():
    names = set()
    for f in (PROJ / "target/surefire-reports").glob("TEST-*.xml"):
        try:
            root = ET.parse(f).getroot()
        except ET.ParseError:
            continue
        for tc in root.findall("testcase"):
            if tc.find("failure") is not None or tc.find("error") is not None:
                names.add(tc.get("name"))
    return sorted(names)


def ignore_methods(path, names):
    text = path.read_text(encoding="utf-8")
    added = 0
    for name in names:
        pat = re.compile(r"(?m)^([ \t]*)(public\s+void\s+" + re.escape(name) + r"\s*\()")
        text, n = pat.subn(r"\1@org.junit.Ignore\n\1\2", text, count=1)
        added += n
    path.write_text(text, encoding="utf-8")
    return added


def read_jacoco():
    f = PROJ / "target/site/jacoco/jacoco.xml"
    if not f.exists():
        return None
    root = ET.parse(f).getroot()
    data = {}
    for c in root.findall("counter"):
        t = c.get("type")
        if t in ("LINE", "BRANCH"):
            data[t] = (int(c.get("covered", 0)), int(c.get("missed", 0)))
    return data


def read_pit():
    f = PROJ / "target/pit-reports/mutations.xml"
    if not f.exists():
        return None
    root = ET.parse(f).getroot()
    counts = {}
    detected = 0
    total = 0
    for m in root.findall("mutation"):
        status = m.get("status", "UNKNOWN")
        counts[status] = counts.get(status, 0) + 1
        total += 1
        if m.get("detected") == "true":
            detected += 1
    return counts, detected, total


def main():
    csv_path = RESULTS / "metrics.csv"
    fields = ["run_id", "condition", "rep", "model", "input_tokens", "output_tokens",
              "cache_read_input_tokens", "cache_creation_input_tokens", "thinking_tokens",
              "stop_reason", "compile_ok", "tests", "failures", "errors", "skipped",
              "line_covered", "line_missed", "branch_covered", "branch_missed",
              "mutants_total", "mutants_detected", "killed", "survived", "no_coverage",
              "timed_out", "non_viable", "pit_filtered", "pit_ok"]
    wanted = set(sys.argv[1:])
    rows = {}
    if csv_path.exists():
        with csv_path.open(encoding="utf-8-sig") as f:
            for r in csv.DictReader(f):
                rows[r["run_id"]] = r

    def flush():
        with csv_path.open("w", newline="", encoding="utf-8-sig") as f:
            w = csv.DictWriter(f, fieldnames=fields)
            w.writeheader()
            for r in rows.values():
                w.writerow(r)

    usage = {}
    upath = ROOT / "raw/usage.jsonl"
    if upath.exists():
        for line in upath.read_text(encoding="utf-8").splitlines():
            if line.strip():
                d = json.loads(line)
                usage[d["run_id"]] = d

    for cond in CFG["conditions"]:
        for rep in range(1, CFG["repeats"] + 1):
            rid = f"{cond}_r{rep}"
            if wanted and rid not in wanted:
                continue
            src = ROOT / "tests" / f"{rid}.java"
            if not src.exists():
                print(f"[eval] missing {rid}", flush=True)
                continue
            if TESTPKG.exists():
                shutil.rmtree(TESTPKG)
            TESTPKG.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(src, TESTPKG / "ExpTest.java")

            log = LOGS / f"{rid}.log"
            print(f"[eval] {rid}: mvn test", flush=True)
            run_mvn(["-B", "-q", "clean", "test", "-Dmaven.test.failure.ignore=true"], log)
            compile_ok = (PROJ / "target/test-classes/net/mooctest/ExpTest.class").exists()
            tests, failures, errors, skipped = read_surefire()
            jac = read_jacoco()

            pit_filtered = 0
            pit_ready = compile_ok and tests > 0
            if compile_ok and (failures + errors) > 0:
                names = failing_method_names()
                pit_filtered = ignore_methods(TESTPKG / "ExpTest.java", names)
                print(f"[eval] {rid}: filter {pit_filtered} failing methods for PIT", flush=True)
                run_mvn(["-B", "-q", "test", "-Dmaven.test.failure.ignore=true"],
                        LOGS / f"{rid}.filtered.log")
                ftests, ffail, ferr, _ = read_surefire()
                pit_ready = ftests > 0 and (ffail + ferr) == 0

            pit_ok = False
            pit_counts = {}
            detected = total = 0
            if pit_ready:
                print(f"[eval] {rid}: pit", flush=True)
                rc = run_mvn(["-B", "-q", "org.pitest:pitest-maven:mutationCoverage"], LOGS / f"{rid}.pit.log")
                pit = read_pit()
                if pit:
                    pit_ok = rc == 0
                    pit_counts, detected, total = pit
            else:
                (LOGS / f"{rid}.pit.log").write_text("skipped: no green test suite\n", encoding="utf-8")

            u = usage.get(rid, {})
            row = {
                "run_id": rid, "condition": cond, "rep": rep,
                "model": u.get("model_returned") or u.get("model_requested", ""),
                "input_tokens": u.get("input_tokens", ""),
                "output_tokens": u.get("output_tokens", ""),
                "cache_read_input_tokens": u.get("cache_read_input_tokens", ""),
                "cache_creation_input_tokens": u.get("cache_creation_input_tokens", ""),
                "thinking_tokens": u.get("thinking_tokens", ""),
                "stop_reason": u.get("stop_reason", ""),
                "compile_ok": int(compile_ok), "tests": tests, "failures": failures,
                "errors": errors, "skipped": skipped,
                "line_covered": jac["LINE"][0] if jac and "LINE" in jac else "",
                "line_missed": jac["LINE"][1] if jac and "LINE" in jac else "",
                "branch_covered": jac["BRANCH"][0] if jac and "BRANCH" in jac else "",
                "branch_missed": jac["BRANCH"][1] if jac and "BRANCH" in jac else "",
                "mutants_total": total, "mutants_detected": detected,
                "killed": pit_counts.get("KILLED", 0), "survived": pit_counts.get("SURVIVED", 0),
                "no_coverage": pit_counts.get("NO_COVERAGE", 0),
                "timed_out": pit_counts.get("TIMED_OUT", 0),
                "non_viable": pit_counts.get("NON_VIABLE", 0),
                "pit_filtered": pit_filtered, "pit_ok": int(pit_ok),
            }
            rows[rid] = row
            flush()
            print(f"[eval] {rid}: compile={compile_ok} tests={tests} fail={failures} "
                  f"line={row['line_covered']}/{row['line_covered'] + row['line_missed'] if jac else '-'} "
                  f"pit={detected}/{total}", flush=True)

    flush()
    print(f"[eval] wrote {csv_path} ({len(rows)} rows)", flush=True)


if __name__ == "__main__":
    main()
