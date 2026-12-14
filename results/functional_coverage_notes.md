# 功能点覆盖判定记录

判定口径（与报告一致，二分）：
某功能点被覆盖 ⇔ 至少存在一个**通过**的测试方法，执行该功能点路径并断言其全部分支；
异常路径须断言异常类型与消息，打印路径须捕获 stdout 后断言。失败测试不计入。

下表的"未覆盖点"给出每个套件扣分的原因（证据来自对应 `tests/*.java` 与 `results/logs/*.log`）。

| 套件 | 覆盖数/15 | 未覆盖点 | 证据 |
|---|---|---|---|
| zero_shot_r1 | 15 | — | 含容量 5/10 用例（`testAddRoomCapacityAboveDocumentedLimit`）、非空闲删除（`testRemoveRoomNotFree`） |
| zero_shot_r2 | 11 | FP06 FP09 FP10 FP14 | FP06：`testAddRoomRejectsCapacityAboveFour` 失败（实现接受 5）；FP09：`testRemoveRoomFromListRejectsNonFreeRoom` 失败；FP10：`testPrintAllRoomsInfoStateOrder` 按文档顺序断言而失败；FP14：`testManagerCheckInRejectsNonPositiveDays` 因状态副作用失败 |
| zero_shot_r3 | 13 | FP06 FP09 | 无容量 5 的用例；无非空闲房删除用例 |
| few_shot_r1 | 11 | FP06 FP09 FP12 FP14 | FP12：`setRoomCodeRejectsIllegalValues` 把合法房号 401 当作非法，测试失败；FP14：`checkInRejectsNonPositiveDays` 第二次调用因状态已变抛 ISE |
| few_shot_r2 | 13 | FP06 FP09 | 无容量 5；无非空闲删除 |
| few_shot_r3 | 13 | FP06 FP09 | 无容量 5；仅删除空闲房 |
| boundary_r1 | 14 | FP10 | `testPrintAllRoomsInfoSortOrder` 按文档顺序断言而失败 |
| boundary_r2 | 15 | — | 容量 5/10、非空闲删除均有通过用例；唯一的失败是折扣算术错误，不影响 FP14 的其余分支 |
| boundary_r3 | 14 | FP10 | `testPrintAllRoomsInfoOrder` 按文档顺序断言而失败 |
| coverage_r1 | 13 | FP06 FP09 | 无容量 5；仅删除空闲房 |
| coverage_r2 | 14 | FP06 | 无容量 5；`testRemoveRoomFromListNotFree` 覆盖 FP09 |
| coverage_r3 | 13 | FP06 FP09 | 无容量 5；仅删除空闲房 |

汇总：

| 条件 | 逐次功能点覆盖 | 均值 |
|---|---|---|
| 零样本 | 15 / 11 / 13 | 86.7% |
| Few-shot | 11 / 13 / 13 | 82.2% |
| 边界值 | 14 / 15 / 14 | 95.6% |
| 覆盖率目标 | 13 / 14 / 13 | 88.9% |

