package com.xiaohe66.carpet;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import net.fabricmc.api.ModInitializer;

import java.util.Map;

/**
 * Sanr Carpet —— 给铜傀儡分类机做 AI 精简的 Carpet 附属。
 *
 * 不实现 Minecraft 的任何渲染/界面逻辑，只在服务端注册 Carpet 规则；
 * 行为改动全部在 mixin 里按规则开关执行。
 */
public final class SanrCarpetMod implements ModInitializer, CarpetExtension {

    public static final String MOD_ID = "sanr-carpet";

    @Override
    public void onInitialize() {
        CarpetServer.manageExtension(this);
        SanrCarpetCommand.register();
    }

    @Override
    public void onGameStarted() {
        CarpetServer.settingsManager.parseSettingsClass(SanrCarpetSettings.class);
    }

    @Override
    public Map<String, String> canHasTranslations(String lang) {
        return SanrCarpetTranslations.get(lang);
    }
}
