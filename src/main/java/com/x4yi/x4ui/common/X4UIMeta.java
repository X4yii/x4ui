package com.x4yi.x4ui.common;

import org.apache.logging.log4j.Logger;

public final class X4UIMeta {
    public static final String MODID = "x4ui";
    public static final String NAME = "X4UI";
    public static final String VERSION = "r1.0b8";

    private static volatile Logger logger;

    private X4UIMeta() {}

    public static Logger getLogger() {
        return logger;
    }

    public static void setLogger(Logger log) {
        logger = log;
    }
}
