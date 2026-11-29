package net.doxaiz.hwhelper.render.font;

public final class Fonts {

    private static final String DIR = "/assets/doxaiz_hw_helper/fonts/";

    public static final FontRenderer REGULAR = new FontRenderer("doxaiz_inter_regular",
            DIR + "inter-latin-400.ttf", DIR + "inter-cyrillic-400.ttf");

    public static final FontRenderer SEMIBOLD = new FontRenderer("doxaiz_inter_semibold",
            DIR + "inter-latin-600.ttf", DIR + "inter-cyrillic-600.ttf");

    private Fonts() {
    }
}
