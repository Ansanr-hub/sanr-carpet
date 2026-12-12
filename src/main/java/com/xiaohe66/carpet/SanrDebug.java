package com.xiaohe66.carpet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 单只铜傀儡的行为追踪（/sanrcarpet trace 开关）。 */
public final class SanrDebug {

    private static final Logger LOG = LoggerFactory.getLogger("AnsanrCarpetTrace");
    private static CopperGolem traced;

    private SanrDebug() {
    }

    public static void trace(CopperGolem golem) {
        traced = golem;
    }

    public static void clear() {
        traced = null;
    }

    public static CopperGolem traced() {
        return traced;
    }

    public static boolean shouldLog(Entity body) {
        return traced != null && body == traced && !traced.isRemoved();
    }

    public static void log(String message) {
        LOG.info("[trace] " + message);
    }
}
