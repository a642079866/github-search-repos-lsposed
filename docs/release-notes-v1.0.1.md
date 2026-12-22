# GitHub for Android 搜索默认仓库 v1.0.1 / Search: Repositories First v1.0.1

**LSPosed 模块：GitHub 安卓客户端主页搜索框输入关键词后按回车开始搜索，默认搜索仓库而不是搜索代码。**
**LSPosed module for GitHub for Android: pressing Enter after typing in the home search box searches Repositories by default, not Code.**

项目地址 / Project: https://github.com/a642079866/github-search-repos-lsposed

## 更新内容 / What's new in v1.0.1

- 项目地址写入编译产物 APK：模块描述、`meta-data`（`ghsearch_project_url`）、模块说明页可点击链接、加载日志首行；`build.sh` 构建前校验地址一致。
  Project URL embedded in the APK: module description, `meta-data` (`ghsearch_project_url`), clickable link on the module info page, first log line on load; `build.sh` verifies the URL before building.
- 模块说明页重做：滚动视图 + edge-to-edge 系统栏留白，说明改中英双语，项目地址可点击。
  Info page reworked: scrollable, edge-to-edge insets, bilingual text, clickable project URL.
- README 改为中英双语。 / README is now bilingual (Chinese + English).

## 功能 / Features

- 主页搜索回车后结果列表不再出现「代码」段，直接以「仓库」开头。
  After pressing Enter, the result list no longer has a Code section and starts with Repositories.
- 输入联想不再出现「Code with "…"」，第一条变为「Repositories with "…"」。
  The `Code with "…"` suggestion is removed; the first suggestion is `Repositories with "…"`.
- 兜底：残留的代码搜索入口重定向到仓库搜索结果页。
  Fallback: any remaining code-search entry is redirected to repository results.
- 仓库内文件搜索不受影响。 / In-repository file search is untouched.

## 适配 / Compatibility

- GitHub for Android `1.287.0`（versionCode `958`），Android 16 (API 36)，LSPosed 2.1.1 (API 102)
- 模块包名 / Package: `com.wb.ghsearch`，versionCode `2`，versionName `1.0.1`

## 安装 / Install

1. 安装 `GitHubSearchRepos-v1.0.1.apk`，在 LSPosed 管理器中启用模块并确认作用域为「GitHub」（`com.github.android`）。
   Install the APK, enable the module in LSPosed Manager and confirm the scope is GitHub (`com.github.android`).
2. 强行停止 GitHub 后重新打开。 / Force-stop GitHub and reopen it.
3. 在主页搜索框输入关键词并按回车验证。 / Type a query in the home search box and press Enter.

校验 / Verify (SHA-256):

```
fa1ac1cce1cfecf2945e7b8bc90c86f7e635149fd01a03fef4a1c3ac9e6bf0ce  GitHubSearchRepos-v1.0.1.apk
```
