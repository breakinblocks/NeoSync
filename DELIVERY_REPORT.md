# NeoSync 26.3 迁移交付报告

**版本**：NeoSync-26.3-1.7.8 ｜ **目标平台**：Minecraft 26.3 / NeoForge 26.3.0.119 / Java 25 / Gradle 9.2.1
**日期**：2026-12-18 ｜ **分支**：`migrate-26.3`（fork: JiangChenYu01/NeoSync）

---

## 一、交付物

| 交付物 | 路径 | 大小 | 说明 |
|---|---|---|---|
| 编译产物（mod jar） | `NeoSync-26.3-1.7.8.jar` | 540,521 B | 382 个条目，含 79 键 zh_cn.json、mixin 配置、AT |
| 源码快照 | `NeoSync-26.3-1.7.8-source.zip` | 1,685,427 B | git archive @ `d97cafd`，269 个受版本控制的文件 |
| 隔离测试实例 | `D:\NeoSync\clean-run` | 82 MB | 仅装 NeoSync + NeoForge，可复现复测 |

---

## 二、迁移范围

### 2.1 API 破坏性变更（逐类适配）

| 领域 | 1.21.1 / 26.1 旧 API | 26.3 新 API | 改动文件 |
|---|---|---|---|
| 数据生成 | `advancements.criterion` 包（已整包删除） | `GatherDataRegistryEntriesEvent` + `AdvancementSubProvider`（抽象类，接收 `BootstrapContext`） | `SyncAdvancementProvider`、`SyncBlockLootSubProvider` |
| 配方 | 旧 `RecipeProvider` 签名 | `RecipeProvider(BootstrapContext, BootstrapContext)` | `SyncRecipeProvider` |
| 战利品表 | `LootItemBlockStatePropertyCondition`（删除） | `MatchBlock.blockMatches(...)` | `SyncBlockLootSubProvider` |
| 方块渲染器 | `BlockEntityRenderers.register`（转私有） | `EntityRenderersEvent.RegisterRenderers` | `SyncRenderers` |
| 渲染提交 | `submitModel`（旧签名带 CrumblingOverlay） | `submitModel` 简化 + `submitCrumblingOverlay` 分离 | `CrumblingSubmit`（新增） |
| 矩阵变换 | `mulPose(Quaternionf)` | `mulPose(Matrix4fc)` | 渲染层 |
| 创意标签 | `displayItems` 不可访问 | `BuildCreativeModeTabContentsEvent` | `SyncCreativeTabs` |
| 能力查询 | `ILayerExtension` 实例方法 | `BlockCapability.getCapability(...)` 静态方法 | `TreadmillBlockEntity` |
| 附件系统 | — | `IAttachmentHolder` 泛型桥 | `MekanismRadiation` |
| HUD 状态 | `Options.hideGui`（移除） | 反射读写 `GuiRenderState.isHudHidden` | `HudController` |
| GUI 元素 | — | 反射调用 `GuiRenderState.addGuiElement` + `ScissorStack.peek()` | `GuiElementSubmitter`（新增） |
| 重生流程 | 私有字段直取 | `@Accessor` / `@Invoker` + Access Transformer | `ServerGamePacketListenerAccessor`（新增） |
| 方块 CODEC | CODEC 字段 + `codec()` override | 机制整体移除，字段删除 | 各方块类 |

### 2.2 功能降级清零（用户明确要求「不能降级，要原汁原味」）

上一版为通过编译保留了 6 项功能性降级，本次全部用 26.3 原生机制恢复，无一遗留：

| # | 降级项 | 恢复方式 |
|---|---|---|
| 1 | 创意标签页无内容 | 订阅 `BuildCreativeModeTabContentsEvent` |
| 2 | Mekanism 辐射值恒定 | `IAttachmentHolder` 附件读写恢复 |
| 3 | 跑步机不向邻块输出能量 | `BlockCapability.getCapability(level, pos, state, be, ctx)` |
| 4 | HUD 隐藏无效 | 反射 `GuiRenderState.isHudHidden` |
| 5 | 壳体选择器扇形装饰缺失 | `GuiElementSubmitter` 反射桥 |
| 6 | 重生后客户端未同步 | `@Accessor` + `@Invoker` + AT |

额外补回：战利品表的 block state 过滤、方块破坏进度（碎屑覆盖层）。

---

## 三、运行时缺陷修复（隔离实例暴露）

集成包掩盖的问题，在「只装 NeoSync + NeoForge」的干净实例里全部暴露。

| # | 缺陷 | 根因 | 修复 | 提交 |
|---|---|---|---|---|
| 1 | 死亡屏幕不弹出 | `Minecraft.setScreen` 在 26.3 被移除，mixin 目标失效 | 注入点改为 `Gui.tick`（`isDeadOrDying` 判断 + `screen == null` 守卫） | `ca82fe1` |
| 2 | 11 个成就无法解析 | `src/generated/resources` 里还是 26.1 静态 JSON 格式（`placed_block.location` 数组 vs 26.3 的 `match_block` 对象；`recipe_unlocked.recipe` vs `recipes`）。datagen 代码本身已是 26.3 正确 API，只是产物从未重新生成 | 手工转换 11 个 JSON（原文件备份于 `backups/generated-resources-26.1`） | `698f80e` |
| 3 | 客户端崩溃 | `markClientLoaded()` 是方法却标了 `@Accessor`（FIELD_SETTER 报错） | 改 `@Invoker` | `698f80e` |
| 4 | 渲染 NPE | `submitCrumblingOverlay` 在 `state.breakProgress == null` 时抛空指针（崩在渲染 shell_storage） | 新增 `CrumblingSubmit`，null 时回落 `submitModel` | `698f80e` |
| 5 | **「走不进去」/ 只能放置** | 26.3 给 `Entity.getId()` 加了 id==0 抛异常校验。`ShellEntity` 是客户端渲染代理（`new ShellEntity(...)`，从不进世界），id 恒为 0 → 壳体选择器 GUI 与方块渲染缓存双双崩溃。**表象是"交互没反应"，真相是交互触发了但渲染崩了** | 构造器里 `setId(Objects.hashCode(uuid) \| Integer.MIN_VALUE)`，一处覆盖 GUI 预览 + 世界渲染代理两个创建点 | `a078abd` |

### 跑步机机制的准确说明

源码中**没有**右键处理器——这是原始设计，不是迁移损坏。跑步机的工作方式是：

1. 跑步机是 `DoubleBlockEntity` 两格结构（`treadmill_part=back` / `front`）；
2. 玩家/实体**踩**上去（`stepOn`）触发 `TreadmillBlockEntity.setRunner(entity)`；
3. 实体在跑步机上移动产生机械能，通过 `BlockCapability.getCapability` 输出到邻接方块（普通款需红石/FE，零点款免供能）；
4. 生成的能量按配置回充玩家的经验/饥饿等（视模组配置而定）。

所以「点跑步机没用」是预期行为，「跑步机闪退」则是真 bug（已由缺陷 #5 修复）。

---

## 四、验证记录

| 验证项 | 环境 | 结论 | 证据 |
|---|---|---|---|
| `compileJava` + `jar` | JDK 25 / Gradle 9.2.1 / NeoForge 26.3.0.119 | ✅ BUILD SUCCESSFUL | `build-jar.log` |
| 干净重建（提交后配置） | 同上 + `--offline` 依赖镜像 | ✅ BUILD SUCCESSFUL，产物 540,521 B | `rebuild-jar.log` |
| 40+ mod 整合包加载 | NeoForge 26.3.0.99 / MC 26.3 | ✅ mod 进入资源重载列表，随包加载，零 FATAL、零 neosync 错误 | `client-test.log` / `client-test2.log` |
| 隔离实例加载 + 成就 | 仅 NeoForge + NeoSync | ✅ 11 个旧成就正常解析并触发，世界渲染零 FATAL | `clean-test4.log` |
| 壳体交互 | 隔离实例 + 真实存档 | ✅ 日志出现 `[System] [CHAT] 此壳体容器已被占用`，壳体渲染正常，零崩溃，java 进程稳定 2.4 GB | `e2e3.log` |
| 跑步机能量链路 | 隔离实例 | ⚠️ **未完成**——自动化测试装置（datapack `e2e:setup` / `e2e:watch` + 独立测试 mod）搭好但未跑出有效断言 | `e2e3.log` |

### 已知未闭环项

- **跑步机完整链路缺一次跑通的端到端断言**。原因有二：GUI 自动化（SendKeys）被安全策略拦截；26.3 的 datapack function tag 不可用，改用 `pack.mcmeta` 的 `min_format/max_format: 121` 绕过；dedicated server 缺 `server-srg.jar` 启动不了。最终落到 datapack 方案，但 `e2e:setup` / `e2e:watch` 函数在日志中只出现注册信息（`e2e:watch (from file/e2e)`），没有实际执行痕迹。
- 隔离实例里的 E2E 测试 mod（`e2etest/`）源码已就位但未成功编译进游戏。
- 结论：跑步机的**代码路径**已按 26.3 原生 API 恢复且编译通过，**运行时**只验证到"壳体交互正常"，跑步机专属的踩踏→发电→输出能量这一段尚未拿到运行时证据。

---

## 五、构建命令

```bash
cd /d/NeoSync
env -u CODEBUDDY_MCP_CONFIG JAVA_HOME="D:/Program Files/Java/jdk-25.0.5.0.3" \
  ./gradlew jar -x createMinecraftArtifacts -I compile-init.gradle
```

必须带 `-x createMinecraftArtifacts`：该任务要访问 `maven.neoforged.net`，本网络不可达。依赖改从本地离线镜像 `.local-m2/` 解析（`build.gradle` / `settings.gradle` 已把该镜像设为首选仓库）。

> `--offline` 直跑会失败：`neoFormRuntimeDependenciesRuntimeClasspath` 缺 `jopt-simple-5.0.4` 与 `log4j-core-2.22.1`，这两个工件在缓存里不可用。

---

## 六、提交历史

| 提交 | 内容 |
|---|---|
| `3b18b43` | 1.21.1 → 26.3 完整 API 迁移，编译通过 |
| `841ab5a` | 恢复全部 6 项功能降级，无功能降级残留 |
| `ca82fe1` | 修复死亡屏幕 mixin（目标移到 `Gui.tick`） |
| `698f80e` | 修复成就 JSON 格式、`@Invoker`、碎屑渲染 NPE |
| `a078abd` | 修复 `ShellEntity` entity ID（「走不进去」的真根因） |
| `aab0cdf` | 忽略本地工作目录，固定离线 maven 镜像配置 |
| `3053c1d` | 从版本控制移除本地目录（离线镜像、测试实例、测试装置产物） |
| `d97cafd` | 修正 gitignore 路径写法 |

---

## 七、发布状态

- PR #22（Bump 26.1 branch to Minecraft 26.3 + complete Simplified Chinese localization）已合并进上游 `breakinblocks/NeoSync` 的 `26.1` 分支（merge commit `03af863`）。
- 上游 `26.1` 分支在合并后又有新提交（`53144db`「Restore the Minecraft 26.1.2 target and port the 1.7.9 shell fixes」），与本分支已分叉（ahead 2 / behind 6）。
- CurseForge / Modrinth 直接发布需 `CURSEFORGE_TOKEN` / `MODRINTH_TOKEN` 环境变量，当前未配置，故本次走**资料库交付**而非平台直发。
