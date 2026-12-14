# 软件分析与测试实验作业 1 · Hotel 单元测试生成：提示词策略对照实验

## 研究问题
在模型、温度、生产代码上下文和输出格式完全相同的前提下，四种提示词策略（零样本、Few-shot、边界值清单、覆盖率目标）生成的 JUnit 4 测试，在功能点覆盖率、JaCoCo 行/分支覆盖率、PIT 变异得分、编译/测试通过率和 token 消耗上相差多少？

## 主要结果（各条件 3 次重复的均值）

| 策略 | 功能点覆盖（15 点） | 行覆盖 | 分支覆盖 | 变异得分 | 变异强度 | 通过率 | 平均 token |
|---|---|---|---|---|---|---|---|
| 零样本（基线） | 86.7% | 98.91% | 98.02% | 91.9% | 92.1% | 93.1% | 27 797 |
| Few-shot | 82.2% | 98.60% | 98.02% | 92.6% | 93.1% | 98.3% | 27 520 |
| 边界值清单 | 95.6% | 99.38% | 98.41% | 87.6% | 92.7% | 96.6% | 30 409 |
| 覆盖率目标 | 88.9% | 99.07% | 98.02% | 91.2% | 91.4% | 100% | 23 497 |

完整数字见 `results/summary.csv`、逐次数据见 `results/metrics.csv`，两页报告见 `report/report.pdf`。

## 目录
- `project/`：Maven 工程（生产代码未改动；原始样例测试位于 `original/`，不参与测量）
- `prompts/`：`system.txt`、`task_common.txt`（共享任务模板）、`strategies.json`（四种策略文本）
- `harness/generate.py`：按条件重复调用 API，保存测试代码与原始响应；`--strict` 禁用备用模型，可只跑指定 run id
- `harness/evaluate.py`：逐个套件运行 `mvn test`、JaCoCo、PIT，增量写入 `results/metrics.csv`
- `harness/make_charts.py`：汇总 `results/summary.csv` 与 `results/summary.png`
- `tests/`：12 份原始生成的 `ExpTest.java`（未人工修改）
- `raw/`：每次调用的提示词全文、完整响应 JSON、`usage.jsonl`
- `results/`：指标 CSV、功能点矩阵与判定记录、构建日志、图表
- `report/`：两页 A4 报告（`report.html` 与 `report.pdf`）
- `functional_points.md`：15 个功能点及判定要素

## 复现
1. 准备 JDK 17 与 Maven 3.9.x（本机使用 `../tools/` 下的便携版）。
2. 配置 `config.json` 中的服务地址、模型与生成参数；API 密钥放在环境变量 `DEEPSEEK_API_KEY` 中，不写入仓库。
3. `python harness/generate.py`（4 条件 × 3 次；已存在的测试会跳过）。
4. `python harness/evaluate.py`（可只传部分 run id，例如 `python harness/evaluate.py zero_shot_r1`）。
5. 按 `functional_points.md` 人工核对功能点，写入 `results/functional_coverage.csv`。
6. `python harness/make_charts.py` 生成汇总表与图。

## 关键控制变量
- 模型：DeepSeek V4.1 Flash；`raw/usage.jsonl` 记录每次请求的模型与用量。
- `temperature=0.3`，`max_tokens=32000`，同一系统提示词、同一份生产代码、同一输出格式；每次生成只发一次请求，不使用 Agent。
- 每个条件重复 3 次；指标取均值，逐次数据同时保留。

## 度量口径
- 功能点：二分，某点被覆盖当且仅当存在**通过**的测试方法执行该路径并断言其全部分支；失败测试不计入功能点覆盖。
- 行/分支：JaCoCo 0.8.12，取未过滤原始套件的运行结果。
- 变异：PIT 1.17.1，`targetClasses=net.mooctest.*`，默认变异算子。PIT 要求绿色套件，故失败方法仅在 PIT 运行前加 `@org.junit.Ignore`（`pit_filtered` 记录数量），并额外报告剔除未覆盖变异体的变异强度（PIT test strength）。
- token：输入（`input_tokens` + `cache_read_input_tokens` + `cache_creation_input_tokens`）+ 输出（含推理 token）。
