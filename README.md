# GitHub for Android 搜索默认仓库 / GitHub for Android Search: Repositories First by Default

**LSPosed / Xposed 模块：在 GitHub 安卓客户端主页搜索框输入关键词，按回车开始搜索时，默认搜索仓库，而不是搜索代码。**

**LSPosed / Xposed module for the official GitHub Android app: when you type a query in the home search box and press Enter to search, it searches Repositories by default instead of Code.**

项目地址 / Project: **https://github.com/a642079866/github-search-repos-lsposed**
下载 / Download: **https://github.com/a642079866/github-search-repos-lsposed/releases/latest**

| 项目 / Item | 值 / Value |
| --- | --- |
| 模块包名 / Module package | `com.wb.ghsearch` |
| 适配客户端 / Target app | GitHub for Android `1.287.0`（versionCode `958`） |
| 适配模块 / Module version | `v1.0.1`（versionCode `2`） |
| 实测环境 / Tested on | 一加 13 / OnePlus 13, Android 16 (API 36), LSPosed 2.1.1 (API 102) |
| 产物 / Artifact | `release/GitHubSearchRepos-v1.0.1.apk` |

---

## 中文说明

### 效果

| 位置 | 修改前 | 修改后 |
| --- | --- | --- |
| 输入联想 | 第一行是「具有 "react" 的代码」，其余是仓库 / 议题 / PR / 人员 / 组织 / 跳转 | 不再出现「代码」行，第一行直接是「包含 "react" 的仓库」 |
| 回车后的结果列表 | 第一段是「代码」（带高亮的代码片段），往下才是「仓库」「议题」… | 没有「代码」段，第一段直接是「仓库」，然后是「议题」等 |

实测截图见 `docs/images/`：

- `01-before-suggestions-code-first.png` / `02-before-results-code-first.png`：原版行为，联想首行和结果首段都是「代码」
- `03-after-suggestions-repos-first.png` / `04-after-results-repos-first.png`：启用模块后，联想首行是「仓库」，结果首段是「仓库」（react / typescript-cheatsheets / duxianwei520…），无任何代码段
- `05-info-page-url.png`：模块说明页（含可点击的项目地址）

### 逆向分析结论（客户端 1.287.0）

> 客户端被 R8 混淆，大量类位于**默认包**。jadx 反编译时把默认包显示为 `defpackage`，所以源码里看到 `defpackage.xui`，实际 DEX 类名是 `xui`（模块里必须写 `xui`，写 `defpackage.xui` 会 `ClassNotFoundException`）。

主页搜索入口是 `com.github.android.home.search.GlobalSearchFragment` + 它的 ViewModel `xui`（构造时注入 `sui` 搜索用例）：

1. **输入联想**（`xui#s(continuation)`，每次输入字符触发）
   - 查询非空时：若账号 `capabilities` 含 `CodeSearch`（`yn6.J`，服务端能力 `code_search`），先 `add(new w6z(query))`（文案 `search_filter_code_with_query` = `Code with "%s"`），再依次加 `c7z`（仓库）、`x6z`（议题）、`b7z`（PR）、`a7z`（人员）、`z6z`（组织），最后可能加 `y6z`（跳转）。
   - `w6z` 点击 → `GlobalSearchFragment.I3()` → `GlobalCodeSearchResultsRoute`（代码搜索页）
   - `c7z` 点击 → `GlobalSearchFragment.M3()` → `SearchResultsRoute(SearchViewModelType.REPOSITORY)`（仓库结果页）
2. **回车提交**（`SearchView.OnQueryTextListener.onQueryTextSubmit` → `qpi` case 1）
   - 保存最近搜索（`tui` case 2），`ujo.j(gby.b(null))` 置加载态，然后 `tui` case 3 调 `pui.b(query, !hasCodeSearchCapability)`。
   - 三个 `pui` 实现 `f13` / `s03` / `y03` 的 `b(String, boolean)` 分别构造 GraphQL 请求 `fsi` / `dsi` / `esi`，第二个参数就是 **`skipCodeSearch`**（查询里 `code: codeSearch(...) @skip(if: $skipCodeSearch)`）。
   - 响应 `lpi` 回到 `lme` case 12 组装结果列表，顺序是：**代码**（`lpi.k()` 非空才加）→ 仓库 → 议题 → PR → 人员 → 组织。所以原版回车后「代码」永远排第一段。
3. 仓库内文件页的代码搜索走的是另一条链路（`pui.a(String, String)`），本模块**不碰**，仓库内代码搜索保持原样。

### 模块做了什么（3 类 5 个 hook）

全部在 `module/src/com/wb/ghsearch/HookEntry.java`：

| # | Hook 点 | 做法 | 作用 |
| --- | --- | --- | --- |
| 1 | `f13#b(String, boolean)`、`s03#b(String, boolean)`、`y03#b(String, boolean)` | before hook 把第二个参数强制改成 `true` | 全局搜索请求 `skipCodeSearch=true`，服务端不再返回代码结果 → 结果列表没有「代码」段，仓库成为第一段 |
| 2 | `xui#s(g1a)`（返回 `ArrayList`） | after hook 把列表里的 `w6z` 实例移除（协程挂起时结果是 `COROUTINE_SUSPENDED`，不是 `List`，直接跳过，恢复后那次返回再过滤） | 联想列表去掉「Code with "…"」，第一条变成「Repositories with "…"」 |
| 3 | `GlobalSearchFragment#I3()` | 整方法替换为调用 `M3()` | 兜底：主页搜索里任何仍走到「代码搜索入口」的路径都改为打开仓库搜索结果页 |

每个 hook 都单独 try/catch 并打日志（`[GhSearchRepos]` 前缀，`XposedBridge.log`），单个类改名不会影响其余 hook。

### 项目地址写在了哪里（v1.0.1 起）

项目地址 `https://github.com/a642079866/github-search-repos-lsposed` 已写入编译产物 APK 的以下位置：

- `AndroidManifest.xml`：模块描述 `xposeddescription`（LSPosed 模块列表里可见）与自定义 `meta-data` `ghsearch_project_url`（资源 `@string/project_url`）
- `HookEntry.java`：常量 `PROJECT_URL`，模块加载日志首行会打印 `loaded: process=com.github.android module=v1.0.1 https://github.com/...`
- `InfoActivity.java`：桌面图标打开的说明页首屏显示可点击的项目地址
- `module/build.sh`：构建前校验源码、资源与脚本里的项目地址一致，不一致直接失败

### 构建

不依赖 Gradle / 网络，脚本直接 `javac + d8 + aapt2 + zipalign + apksigner`：

```bash
cd module && ./build.sh
# 输出 ../release/GitHubSearchRepos-v1.0.1.apk
```

依赖：`libs/xposed-api-82.jar`（API 82 桩）、`$HOME/Android` 下 build-tools 35.0.0 / platform android-35、JDK 21 的 javac/keytool。首次构建会在 `libs/` 生成调试签名 keystore `ghsearch-debug.keystore`（口令 `androidandroid`，仅用于本模块的调试签名）。

### 安装与启用（已在真机验证）

```bash
adb install -r release/GitHubSearchRepos-v1.0.1.apk
```

1. 打开 LSPosed 管理器 → 模块 → 找到「GitHub 搜索默认仓库」→ 打开「启用模块」开关；
   作用域已通过清单里的 `xposedscope` 预设为「GitHub (`com.github.android`)」，确认勾选即可。
2. 强行停止 GitHub 后重新打开：

```bash
adb shell am force-stop com.github.android
adb shell monkey -p com.github.android -c android.intent.category.LAUNCHER 1
```

3. 主页右上角搜索框输入关键词并回车验证。

日志确认（`adb logcat | grep GhSearchRepos`）：

```
[GhSearchRepos] loaded: process=com.github.android module=v1.0.1 https://github.com/a642079866/github-search-repos-lsposed
[GhSearchRepos] hooked f13#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked s03#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked y03#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked xui#s(continuation) -> drop Code suggestion
[GhSearchRepos] hooked GlobalSearchFragment#I3 -> M3
[GhSearchRepos] removed Code suggestion from global search suggestions   ← 输入时每次联想过滤都会打印
```

### 客户端升级后的维护提示

GitHub 客户端每次发版都可能重新分配混淆名。升级后若模块失效，按下面顺序在新 APK 里重新定位，通常只需改 `HookEntry.java` 顶部的 5 个类名 / 方法名：

1. `strings.xml` 搜 `search_filter_code_with_query`（`Code with "%s"`）→ 引用它的类 = 新的 `w6z`；搜 `search_filter_repos_with_query` → 新 `c7z`。
2. 新 `w6z` 所在 ViewModel（构造参数含 `sui`/`mf0`/`zgi`/`lta`，有 `s(continuation)` 方法）→ 新 `xui`；其 `s()` 里对账号 `capabilities` 判 `CodeSearch` 后 `add(new w6z(...))`。
3. 搜 GraphQL 字符串 `skipCodeSearch`（`query GlobalSearch(...)`）→ 请求类 `fsi/dsi/esi` → 找到调用它们构造方法的 `pui` 实现（`b(String, boolean)` 三个）。
4. `GlobalSearchFragment`（包名 `com.github.android.home.search` 未混淆）中：进代码搜索页 `GlobalCodeSearchResultsRoute` 的方法 = 新 `I3`；进仓库结果页 `SearchResultsRoute(REPOSITORY)` 的方法 = 新 `M3`。

### 目录

```
GitHubSearchRepos/
├── module/                 # 模块源码、清单、资源、build.sh
├── libs/                   # xposed-api-82.jar、调试签名
├── release/                # 构建产物 APK
├── docs/images/            # 实测前后对比截图、说明页截图
└── README.md
```

---

## English

### What it changes

| Where | Before | After |
| --- | --- | --- |
| Search suggestions | First row is `Code with "react"`, followed by repositories / issues / PRs / users / orgs / jump | No `Code` row at all; the first row is `Repositories with "react"` |
| Results after pressing Enter | First section is `Code` (highlighted code snippets), then `Repositories`, `Issues`, … | No `Code` section; the list starts with `Repositories`, then `Issues`, etc. |

Screenshots are in `docs/images/`:

- `01-before-suggestions-code-first.png`, `02-before-results-code-first.png`: stock behaviour (Code first in both suggestions and results)
- `03-after-suggestions-repos-first.png`, `04-after-results-repos-first.png`: with the module enabled (Repositories first, no Code section)
- `05-info-page-url.png`: the module info page showing the clickable project URL

### How it works (reverse-engineered on app 1.287.0)

The app is R8-obfuscated and many classes live in the **default package**. jadx prints the default package as `defpackage`, so `defpackage.xui` in decompiled output is actually the DEX class `xui` (the module must reference `xui`; `defpackage.xui` throws `ClassNotFoundException`).

The home search screen is `com.github.android.home.search.GlobalSearchFragment` with ViewModel `xui` (which receives the `sui` search use case):

1. **Suggestions** (`xui#s(continuation)`, triggered on every keystroke): when the account has the `CodeSearch` capability (`yn6.J`, server capability `code_search`), it first adds `w6z` (`Code with "%s"`), then `c7z` (repositories), `x6z` (issues), `b7z` (PRs), `a7z` (users), `z6z` (orgs) and optionally `y6z` (jump). Tapping `w6z` opens `GlobalSearchFragment.I3()` → `GlobalCodeSearchResultsRoute`; tapping `c7z` opens `GlobalSearchFragment.M3()` → `SearchResultsRoute(SearchViewModelType.REPOSITORY)`.
2. **Submit (Enter)**: `SearchView.OnQueryTextListener.onQueryTextSubmit` → `qpi` case 1 → saves recent search, sets loading state, then calls `pui.b(query, !hasCodeSearchCapability)`. The three `pui` implementations `f13` / `s03` / `y03` build the GraphQL requests `fsi` / `dsi` / `esi`; the second boolean parameter is **`skipCodeSearch`** (`code: codeSearch(...) @skip(if: $skipCodeSearch)`). The response is assembled in `lme` case 12 in the order **Code → Repositories → Issues → Pull requests → Users → Organizations**, which is why Code is always the first section in stock behaviour.
3. In-repository file search uses a different path (`pui.a(String, String)`) and is intentionally **left untouched**.

### The 5 hooks (3 groups)

All in `module/src/com/wb/ghsearch/HookEntry.java`:

| # | Hook | Technique | Effect |
| --- | --- | --- | --- |
| 1 | `f13#b(String, boolean)`, `s03#b(String, boolean)`, `y03#b(String, boolean)` | before hook forces the second argument to `true` | Global search is sent with `skipCodeSearch=true`, so no code results come back and Repositories becomes the first section |
| 2 | `xui#s(g1a)` (returns `ArrayList`) | after hook removes `w6z` instances from the list (suspended coroutine returns `COROUTINE_SUSPENDED`, not a `List`, so it is skipped and filtered on resume) | Drops the `Code with "…"` suggestion; the first suggestion becomes `Repositories with "…"` |
| 3 | `GlobalSearchFragment#I3()` | whole-method replacement calling `M3()` | Safety net: any remaining code-search entry in home search opens repository results instead |

Every hook is wrapped in its own try/catch and logs with the `[GhSearchRepos]` prefix via `XposedBridge.log`, so one renamed class cannot break the other hooks.

### Where the project URL lives (since v1.0.1)

`https://github.com/a642079866/github-search-repos-lsposed` is embedded into the compiled APK:

- `AndroidManifest.xml`: module description `xposeddescription` (visible in the LSPosed module list) and custom `meta-data` `ghsearch_project_url` (resource `@string/project_url`)
- `HookEntry.java`: constant `PROJECT_URL`; the first log line on load is `loaded: process=com.github.android module=v1.0.1 https://github.com/...`
- `InfoActivity.java`: launcher page shows the clickable project URL at the top
- `module/build.sh`: fails the build if the URL in source, resources and the script differs

### Build

No Gradle or network needed — plain `javac + d8 + aapt2 + zipalign + apksigner`:

```bash
cd module && ./build.sh
# -> ../release/GitHubSearchRepos-v1.0.1.apk
```

Requires `libs/xposed-api-82.jar`, build-tools 35.0.0 / platform android-35 under `$HOME/Android`, and JDK 21 (`javac`/`keytool`). The first build generates the debug signing keystore `libs/ghsearch-debug.keystore` (password `androidandroid`, used only for this module's debug signature).

### Install and enable (verified on a real device)

```bash
adb install -r release/GitHubSearchRepos-v1.0.1.apk
```

1. Open LSPosed Manager → Modules → enable **GitHub 搜索默认仓库**. The scope is pre-set to GitHub (`com.github.android`) via `xposedscope` in the manifest; just confirm it is checked.
2. Force-stop GitHub and reopen it:

```bash
adb shell am force-stop com.github.android
adb shell monkey -p com.github.android -c android.intent.category.LAUNCHER 1
```

3. Type a query in the search box on the home screen and press Enter.

Log check (`adb logcat | grep GhSearchRepos`):

```
[GhSearchRepos] loaded: process=com.github.android module=v1.0.1 https://github.com/a642079866/github-search-repos-lsposed
[GhSearchRepos] hooked f13#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked s03#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked y03#b(String, boolean) -> skipCodeSearch = true
[GhSearchRepos] hooked xui#s(continuation) -> drop Code suggestion
[GhSearchRepos] hooked GlobalSearchFragment#I3 -> M3
[GhSearchRepos] removed Code suggestion from global search suggestions
```

### Maintenance after a GitHub app update

Obfuscated names are reassigned on every release. If the module stops working after an update, relocate them in the new APK as follows — usually only the 5 class/method names at the top of `HookEntry.java` need changing:

1. In `strings.xml`, find `search_filter_code_with_query` (`Code with "%s"`) → the class referencing it is the new `w6z`; `search_filter_repos_with_query` → new `c7z`.
2. The ViewModel containing the new `w6z` (constructor takes `sui`/`mf0`/`zgi`/`lta`, has `s(continuation)`) → new `xui`; it checks the `CodeSearch` capability and calls `add(new w6z(...))`.
3. Find the GraphQL string `skipCodeSearch` (`query GlobalSearch(...)`) → request classes `fsi/dsi/esi` → their callers are the `pui` implementations (`b(String, boolean)`).
4. In `GlobalSearchFragment` (unobfuscated package `com.github.android.home.search`): method opening `GlobalCodeSearchResultsRoute` = new `I3`; method opening `SearchResultsRoute(REPOSITORY)` = new `M3`.

### Layout

```
GitHubSearchRepos/
├── module/                 # module source, manifest, resources, build.sh
├── libs/                   # xposed-api-82.jar, debug keystore
├── release/                # built APK
├── docs/images/            # before/after screenshots, info page screenshot
└── README.md
```
