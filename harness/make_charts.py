#!/usr/bin/env python3
import csv, json, pathlib, statistics

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = pathlib.Path(__file__).resolve().parent.parent
CFG = json.loads((ROOT / "config.json").read_text(encoding="utf-8"))
plt.rcParams["font.sans-serif"] = ["SimHei", "Microsoft YaHei", "SimSun"]
plt.rcParams["axes.unicode_minus"] = False

rows = list(csv.DictReader((ROOT / "results/metrics.csv").open(encoding="utf-8-sig")))
labels = {"zero_shot": "零样本", "few_shot": "Few-shot", "boundary": "边界值", "coverage": "覆盖率目标"}


def f(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return None


def mean(xs):
    xs = [x for x in xs if x is not None]
    return statistics.mean(xs) if xs else None


summary = {}
for cond in CFG["conditions"]:
    rs = [r for r in rows if r["condition"] == cond]
    line = [f(r["line_covered"]) / (f(r["line_covered"]) + f(r["line_missed"])) * 100
            for r in rs if f(r["line_covered"]) is not None and (f(r["line_covered"]) + f(r["line_missed"])) > 0]
    branch = [f(r["branch_covered"]) / (f(r["branch_covered"]) + f(r["branch_missed"])) * 100
              for r in rs if f(r["branch_covered"]) is not None and (f(r["branch_covered"]) + f(r["branch_missed"])) > 0]
    mut = []
    strength = []
    for r in rs:
        total = f(r["mutants_total"]) or 0
        detected = f(r["mutants_detected"]) or 0
        nonviable = f(r["non_viable"]) or 0
        nocov = f(r["no_coverage"]) or 0
        if total - nonviable > 0:
            mut.append(detected / (total - nonviable) * 100)
        if total - nonviable - nocov > 0:
            strength.append(detected / (total - nonviable - nocov) * 100)
    compile_rate = mean([f(r["compile_ok"]) * 100 for r in rs])
    pass_rate = mean([((f(r["tests"]) or 0) - (f(r["failures"]) or 0) - (f(r["errors"]) or 0))
                      / f(r["tests"]) * 100 for r in rs if f(r["tests"])])
    tokens = mean([(f(r["input_tokens"]) or 0) + (f(r["cache_read_input_tokens"]) or 0)
                   + (f(r["cache_creation_input_tokens"]) or 0) + (f(r["output_tokens"]) or 0) for r in rs])
    fp = None
    fc = ROOT / "results/functional_coverage.csv"
    if fc.exists():
        fr = list(csv.DictReader(fc.open(encoding="utf-8-sig")))
        fp = mean([f(x["covered_count"]) / f(x["total_points"]) * 100
                   for x in fr if x["run_id"] in {r["run_id"] for r in rs}])
    summary[cond] = {"line": mean(line), "branch": mean(branch), "mutation": mean(mut),
                     "strength": mean(strength), "compile": compile_rate, "pass": pass_rate,
                     "tokens": tokens, "functional": fp}

with (ROOT / "results/summary.csv").open("w", newline="", encoding="utf-8-sig") as fh:
    w = csv.writer(fh)
    w.writerow(["condition", "line_pct", "branch_pct", "mutation_pct", "strength_pct",
                "functional_pct", "compile_rate", "pass_rate", "mean_tokens"])
    for c in CFG["conditions"]:
        s = summary[c]
        w.writerow([c] + ["" if s[k] is None else round(s[k], 2)
                          for k in ("line", "branch", "mutation", "strength", "functional",
                                    "compile", "pass", "tokens")])

x = range(len(CFG["conditions"]))
names = [labels.get(c, c) for c in CFG["conditions"]]
colors = ["#4C78A8", "#F58518", "#54A24B", "#E45756"]
fig, axes = plt.subplots(2, 2, figsize=(7.4, 5.0))
ax = axes[0][0]
ax.bar(list(x), [summary[c]["functional"] or 0 for c in CFG["conditions"]], color=colors)
ax.set_title("① 功能点覆盖率 (%)", fontsize=10)
ax.set_ylim(0, 105)
ax.set_xticks(list(x), names, fontsize=9)
for i, c in enumerate(CFG["conditions"]):
    ax.text(i, summary[c]["functional"] or 0, f"{summary[c]['functional']:.1f}", ha="center", va="bottom", fontsize=8.5)

ax = axes[0][1]
w = 0.38
ax.bar([i - w / 2 for i in x], [summary[c]["line"] or 0 for c in CFG["conditions"]], w, label="行覆盖", color="#4C78A8")
ax.bar([i + w / 2 for i in x], [summary[c]["branch"] or 0 for c in CFG["conditions"]], w, label="分支覆盖", color="#F58518")
ax.set_title("② JaCoCo 覆盖率 (%)", fontsize=10)
ax.set_ylim(90, 101)
ax.set_xticks(list(x), names, fontsize=9)
ax.legend(fontsize=8, loc="lower right")

ax = axes[1][0]
ax.bar(list(x), [summary[c]["mutation"] or 0 for c in CFG["conditions"]], color=colors)
ax.set_title("③ PIT 变异得分 (%)", fontsize=10)
ax.set_ylim(0, 105)
ax.set_xticks(list(x), names, fontsize=9)
for i, c in enumerate(CFG["conditions"]):
    ax.text(i, summary[c]["mutation"] or 0, f"{summary[c]['mutation']:.1f}", ha="center", va="bottom", fontsize=8.5)

ax = axes[1][1]
ax.bar(list(x), [summary[c]["tokens"] or 0 for c in CFG["conditions"]], color=colors)
ax.set_title("④ 平均 token 消耗", fontsize=10)
ax.set_xticks(list(x), names, fontsize=9)
for i, c in enumerate(CFG["conditions"]):
    ax.text(i, summary[c]["tokens"] or 0, f"{summary[c]['tokens']:.0f}", ha="center", va="bottom", fontsize=8.5)
fig.tight_layout(pad=0.8)
fig.savefig(ROOT / "results/summary.png", dpi=260)
print(json.dumps(summary, ensure_ascii=False, indent=2))
