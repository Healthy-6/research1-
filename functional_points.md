# 功能点清单（指标 1 的分母）

来源：Hotel 源码文档注释；由 LLM 初提取，人工逐条核对后确定为 13 条。
判定口径：某功能点被覆盖 = 至少一个测试方法执行了该功能点的路径，并对结果做了断言（异常路径断言异常类型/消息；打印路径捕获 stdout 后断言）。不设“部分覆盖”。

| 编号 | 功能点 | 覆盖判定要素 |
|---|---|---|
| FP01 | `Hotel.queryRoom` 查询已存在房间并打印信息 | 调用后 stdout 含该房间字段 |
| FP02 | `Hotel.queryRoom` 查询不存在房间抛异常 | `IllegalArgumentException`，消息含房号 |
| FP03 | `Hotel.addRoom` 价格公式 | 标准/高级/豪华三类价格 = 100+(capacity-1)×20，再 ×1 / ×1.5 / ×2 |
| FP04 | `Hotel.addRoom` 重复房号抛异常 | 第二次添加同房号触发异常 |
| FP05 | `Hotel.addRoom` 非法类型抛异常 | 非三种常量之一触发异常 |
| FP06 | `Hotel.addRoom` 容量校验 | 文档要求 ≤4 人；测试应检查 0、5、10 等取值 |
| FP07 | `Hotel.removeRoomFromList` 正常删除 | 房间从列表移除；文档要求仅空闲房可删 |
| FP08 | `Hotel.removeRoomFromList` 不存在房号抛异常 | 异常消息含房号 |
| FP09 | `Hotel.removeRoomFromList` 非空闲房 | 文档要求抛异常（与实现不一致，见分析） |
| FP10 | `Hotel.printAllRoomsInfo` 排序 | 状态→类型→价格→房号的四级排序输出 |
| FP11 | `Hotel.getFreeRooms` 过滤与排序 | 只含空闲房，类型→价格→房号排序 |
| FP12 | `Room` 字段校验与 `toString` | 房号 101~999 且不含 "00"、类型、容量 1~10、价格 >0 且 ≤2 位小数；输出格式 |
| FP13 | 状态机 `RoomState` 12 种转移 | Free/Booked/CheckIn × book/unsubscribe/checkIn/checkOut 的允许集合与异常集合 |
| FP14 | `Manager.checkIn` 计费 | 天数 1~3 原价、4~7 九折、>7 八折、≤0 异常、房间不存在 NPE |
| FP15 | `Manager.transferPrice` | 四舍五入转罗马数字，0~3999 边界 |

> 注：上表实际为 15 条。报告与分析统一使用本表的 15 条作为分母（早期草稿写 13 条，以本文件为准）。
