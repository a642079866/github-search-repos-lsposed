package com.wb.ghsearch;

import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * GitHub Android 客户端（com.github.android）主页搜索「默认搜仓库」模块。
 *
 * <p>目标版本：GitHub 1.287.0 (versionCode 958)。客户端代码经过 R8 混淆，下面的类名均来自
 * 该版本的逆向分析结果（模块日志里带 [GhSearchRepos] 前缀，可用 logcat 查看命中情况）。
 *
 * <p>三处改动：
 * <ol>
 *   <li><b>跳过代码搜索</b>：主页搜索框回车后会发一个 GlobalSearch GraphQL 请求，同时拿
 *       code / repos / issues / pull requests / users / orgs 六类结果，结果列表把「代码」段排在
 *       最前面。三个 pui 实现类的 {@code b(String, boolean)} 中第二个参数就是
 *       {@code skipCodeSearch}，这里强制置 true，请求里就不再带 codeSearch 字段，
 *       响应自然只剩仓库、议题、PR 等，列表第一段变成「仓库」。</li>
 *   <li><b>去掉输入联想里的「Code with "..."」</b>：{@code xui#s()} 在账号开启 CodeSearch
 *       能力时会把 w6z（「具有 "关键词" 的代码」）插到联想列表第一位，这里在返回前把它移除，
 *       于是第一条联想变成「包含 "关键词" 的仓库」。</li>
 *   <li><b>兜底重定向</b>：主页搜索界面里凡是走 {@code GlobalSearchFragment#I3()}（打开代码
 *       搜索结果页）的入口，一律改为 {@code M3()}（打开仓库搜索结果页）。正常情况下前两条
 *       已经让 I3 不可达，这一条只作保险。</li>
 * </ol>
 */
public class HookEntry implements IXposedHookLoadPackage {

    private static final String TAG = "[GhSearchRepos] ";
    private static final String PKG = "com.github.android";

    /** 项目地址（与 res/values/strings.xml 中的 project_url 保持一致） */
    public static final String PROJECT_URL =
            "https://github.com/a642079866/github-search-repos-lsposed";
    public static final String VERSION = "1.0.1";

    /** 全局搜索用例 pui 的三个实现（分别对应文档里三套不同能力/端点的实现） */
    private static final String[] PUI_IMPLS = {
            "f13",
            "s03",
            "y03",
    };

    private static final String CLS_XUI = "xui";
    private static final String CLS_CONTINUATION = "g1a";
    private static final String CLS_CODE_SUGGESTION = "w6z";
    private static final String CLS_GLOBAL_SEARCH_FRAGMENT =
            "com.github.android.home.search.GlobalSearchFragment";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!PKG.equals(lpparam.packageName)) {
            return;
        }
        ClassLoader cl = lpparam.classLoader;
        log("loaded: process=" + lpparam.processName + " module=v" + VERSION + " " + PROJECT_URL);

        hookSkipCodeSearch(cl);
        hookSuggestionFilter(cl);
        hookCodeSearchRedirect(cl);
    }

    /**
     * 1. 强制 skipCodeSearch=true：让 GlobalSearch 请求不再查询代码。
     */
    private void hookSkipCodeSearch(ClassLoader cl) {
        for (final String clsName : PUI_IMPLS) {
            try {
                Class<?> cls = XposedHelpers.findClass(clsName, cl);
                XposedHelpers.findAndHookMethod(cls, "b", String.class, boolean.class,
                        new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                if (param.args != null && param.args.length > 1) {
                                    param.args[1] = Boolean.TRUE;
                                }
                            }
                        });
                log("hooked " + clsName + "#b(String, boolean) -> skipCodeSearch = true");
            } catch (Throwable t) {
                log("hook " + clsName + "#b failed: " + t);
            }
        }
    }

    /**
     * 2. 过滤联想列表里的「代码」建议项（w6z）。
     */
    private void hookSuggestionFilter(ClassLoader cl) {
        try {
            Class<?> xui = XposedHelpers.findClass(CLS_XUI, cl);
            Class<?> continuation = XposedHelpers.findClass(CLS_CONTINUATION, cl);
            final Class<?> codeSuggestion = XposedHelpers.findClassIfExists(CLS_CODE_SUGGESTION, cl);
            if (codeSuggestion == null) {
                log("class " + CLS_CODE_SUGGESTION + " not found, suggestion filter skipped");
                return;
            }
            Method buildSuggestions = XposedHelpers.findMethodExact(xui, "s", continuation);
            XposedBridge.hookMethod(buildSuggestions, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object result = param.getResult();
                    if (!(result instanceof List)) {
                        return;
                    }
                    try {
                        List<?> list = (List<?>) result;
                        boolean removed = false;
                        for (Iterator<?> it = list.iterator(); it.hasNext(); ) {
                            if (codeSuggestion.isInstance(it.next())) {
                                it.remove();
                                removed = true;
                            }
                        }
                        if (removed) {
                            log("removed Code suggestion from global search suggestions");
                        }
                    } catch (Throwable t) {
                        log("filter suggestions failed: " + t);
                    }
                }
            });
            log("hooked " + CLS_XUI + "#s(continuation) -> drop Code suggestion");
        } catch (Throwable t) {
            log("hook " + CLS_XUI + "#s failed: " + t);
        }
    }

    /**
     * 3. 兜底：主页搜索的代码搜索入口 I3() 改为仓库搜索入口 M3()。
     */
    private void hookCodeSearchRedirect(ClassLoader cl) {
        try {
            Class<?> fragment = XposedHelpers.findClass(CLS_GLOBAL_SEARCH_FRAGMENT, cl);
            final Method repoSearch = XposedHelpers.findMethodExact(fragment, "M3");
            Method codeSearch = XposedHelpers.findMethodExact(fragment, "I3");
            XposedBridge.hookMethod(codeSearch, new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) {
                    try {
                        repoSearch.invoke(param.thisObject);
                        log("redirected GlobalSearchFragment#I3 (code) -> #M3 (repositories)");
                    } catch (Throwable t) {
                        log("redirect I3 -> M3 failed: " + t);
                    }
                    return null;
                }
            });
            log("hooked GlobalSearchFragment#I3 -> M3");
        } catch (Throwable t) {
            log("hook GlobalSearchFragment failed: " + t);
        }
    }

    private static void log(String msg) {
        XposedBridge.log(TAG + msg);
    }
}
