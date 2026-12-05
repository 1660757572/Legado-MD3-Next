# Mochi 导航迁移计划（Nav3 → ui.feice.mochi.navigation）

目标：用仓库内的 Mochi 导航（`MochiNavHost` / `MochiNavigator`）替换 `androidx.navigation3`
主栈，获得侧推、从来源展开、预测性返回的连续手感；平板多栏与浮层场景不退化。

本文只记录方案与已确认的事实，进度按批次更新。代码现状永远是第一手依据。

## 已确认的事实

- Mochi 导航是 **String 路由 + 单栈整屏**：`push(route, from)` / `pop()` / `popTo(index)`，
  没有 list-detail / pane / 浮层场景概念，只有 `MochiTabScaffold` 与 `MochiSidebar`。
- 主图 `MainNavGraph.kt` 有 86 个 `entry<...>`，路由定义在 `MainNavKey.kt`（`sealed interface MainRoute :
  NavKey`，全部 `@Serializable`，共 85 个具体路由）。因此 route ↔ String 编解码可以直接用
  `kotlinx.serialization`，不需要手写 86 个分支。
- 页面内容可以复用：`entryProvider<NavKey> { … }` 返回 `(NavKey) -> NavEntry<NavKey>`，
  `NavEntry.Content()` 能在任意宿主里渲染，不必复制 entry 体。
- `MochiNavHost` 只提供页面级 `SaveableStateHolder`。**不提供** Nav3 的 entry 装饰：
  `NavEntryDecorator.decorate` 是 `internal`（`getDecorate$navigation3_runtime` / `setOnPop$navigation3_runtime`），
  应用模块无法直接复用 `rememberViewModelStoreNavEntryDecorator` 与结果总线装饰器。
- 主栈写入方是 `MainNavigator`（`navigateToRouteInternal` 里大量 `backStack.clear()` / 重建，
  以及 `navigateBack` 的结果回传、`size == 1` 时 finish 宿主），这些语义 Mochi 侧没有对应实现。

## 关键结论

直接 `MochiNavHost(provider(route).Content())` 不可行，会同时丢掉：

1. 每页 ViewModelStore（`koinViewModel` 全部退化成 Activity 单例，多个阅读/目录页共用同一个 VM）；
2. 每页 `SavedStateHandle` / 结果回传（返回时无法把选中的章节、规则回灌）；
3. 返回策略（结果投递、根页 finish、deep link 清栈）；
4. 浮层场景（`ModalOverlaySceneStrategy`）与双栏场景（`ListDetailSceneStrategy`）。

## 阶段划分

### 阶段 A：入口层（第一版曾落地，已在 3.27.4 回退）

- `MainRouteCodec`：`MainRoute` ↔ JSON String（`@Serializable`，85 个路由，无手写分支），
  非 `MainRoute` 的 NavKey 退回 `toString()` 并用内存登记表还原。
- `MochiEntryScope`：以 route 字符串为 key 的 per-page `ViewModelStoreOwner` +
  `SavedStateRegistryOwner` + 可创建 `SavedStateHandle` 的 `CreationExtras`；
  退场动画结束后延迟 900ms 回收 store。
- `MochiMainNavHost`：以 Nav3 `backStack` 为唯一权威镜像 Mochi 栈（`push` / `popTo`），
  手势返回时把 `backStack` 截断到同样长度，根页 `BackHandler` 交回宿主 finish。
  页面用一层无动画 `AnimatedContent` 提供合法的 `LocalNavAnimatedContentScope`。
- 开关：设置 → 外观 → 顶栏与底栏「Mochi 导航（实验）」；`mochiNavigation && !listDetailEnabled`
  才启用，平板/大屏继续走 Nav3。
- 启动保护：进入宿主时写一笔 `bootAttemptAt`，稳定 4 秒后清除；下次冷启动若仍有记录，
  说明上一次在首帧附近崩溃，本次自动退回 Nav3，避免进不去设置页。

> 现状（3.27.4）：第一版实验代码已整体回退，`MochiMainNavHost.kt`、`mochiNavigation` 开关、
> `SetMochiNavigation` intent 与相关文案均删除，正式包只保留 Nav3 路径。本文保留方案记录，
> 下一轮继续时按下面的阶段 B/C/D 重新落地，不要假设这些文件还在。

已知退化（实验模式内接受）：

- 书封面跨页共享元素形变退化为原地出现（`LocalNavAnimatedContentScope` 是无动画的替身）；
- `ModalOverlaySceneStrategy` 标记的浮层路由在实验模式下渲染为整页，失去「压在栈上」的语义；
- 双栏（`ListDetailSceneStrategy`）在实验模式下不可用。

验收：竖屏单栏下核心路径（首页 → 书籍详情 → 阅读 → 目录 → 返回）不丢状态、返回有结果、
每页 VM 独立；双栏窗口下行为与现在一致。

### 阶段 B：浮层页面

`ModalOverlaySceneStrategy` 标记的 sheet 路由改用 Mochi 的 sheet/popover 容器；未覆盖前这
些路由在实验模式下渲染为整页，属于已知退化。

### 阶段 C：多栏

`ListDetailSceneStrategy` 的双栏在 Mochi 侧需要自建 pane 容器（两个 `MochiNavHost` + 共享
来源），在此之前实验模式固定单栏。

### 阶段 D：全量回归

深链、通知冷启动、播放页压在首页之上、阅读器沉浸、预测性返回。

## 风险与门禁

- 每批次都要保留「关开关即回到 Nav3」的能力；不得删除 Nav3 代码路径。
- 实验模式默认关闭；打开后若崩溃，用户可关开关恢复，不阻塞正式包。
- 阶段 A 完成前不改动 `MainNavigator` 的现有语义。
