package com.wb.ghsearch;

import android.app.Activity;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 模块说明页（仅用于在桌面/模块列表里有一个可见入口，不参与 hook）。
 */
public class InfoActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String url = HookEntry.PROJECT_URL;
        String text =
                "GitHub 搜索默认仓库（LSPosed 模块）v" + HookEntry.VERSION + "\n"
                        + "GitHub Search: Repositories First (LSPosed module)\n\n"
                        + "项目地址 / Project: " + url + "\n\n"
                        + "作用对象：GitHub 官方客户端（com.github.android）\n"
                        + "适配版本：1.287.0（versionCode 958）\n\n"
                        + "效果：\n"
                        + "· 主页右上角搜索框输入关键词并回车后，结果列表直接以「仓库」开头，不再出现「代码」结果段；\n"
                        + "· 输入联想里不再出现「具有 \"关键词\" 的代码」，第一条变为「包含 \"关键词\" 的仓库」；\n"
                        + "· 若仍有旧的代码搜索入口被触发，会改为打开仓库搜索结果。\n\n"
                        + "Effect: after typing in the home search box and pressing Enter, results start with "
                        + "Repositories (no Code section); the \"Code with ...\" suggestion is removed.\n\n"
                        + "使用步骤：\n"
                        + "1. 在 LSPosed 管理器中启用本模块，作用域勾选「GitHub」；\n"
                        + "2. 强行停止 GitHub 后重新打开（或重启手机）；\n"
                        + "3. 回到 GitHub 主页搜索框输入关键词，按回车验证。\n\n"
                        + "排查：logcat -s LSPosed-Bridge 或搜索 [GhSearchRepos] 前缀日志，\n"
                        + "可以看到每个 hook 是否命中。";

        float density = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15f);
        tv.setLineSpacing(4f, 1f);
        tv.setPadding((int) (16 * density), (int) (16 * density),
                (int) (16 * density), (int) (24 * density));
        tv.setGravity(Gravity.START);
        Linkify.addLinks(tv, Linkify.WEB_URLS);
        tv.setMovementMethod(LinkMovementMethod.getInstance());

        final ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(tv);
        // targetSdk 35 起强制 edge-to-edge，内容会画到状态栏/导航栏下面，这里按系统栏高度留白
        sv.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        setContentView(sv);
    }
}
