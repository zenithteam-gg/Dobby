package cl.mysticland.dobby;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> API_KEY, MODELO;
    public static final ForgeConfigSpec.IntValue MENSAJES_POR_DIA, APARECE_MIN, APARECE_MAX, SE_QUEDA;
    public static final ForgeConfigSpec.BooleanValue VOZ;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        API_KEY = b.comment("Clave de Gemini. NO la compartas ni la subas a GitHub.").define("apiKey", "");
        MODELO = b.define("modelo", "gemini-3.5-flash-lite");
        MENSAJES_POR_DIA = b.comment("Despues de esto Dobby se va a dormir").defineInRange("mensajesPorDia", 200, 1, 5000);
        APARECE_MIN = b.comment("Minutos minimos entre apariciones").defineInRange("apareceMinutosMin", 10, 1, 1000);
        APARECE_MAX = b.defineInRange("apareceMinutosMax", 30, 1, 1000);
        SE_QUEDA = b.comment("Minutos que se queda si nadie le habla").defineInRange("seQuedaMinutos", 10, 1, 1000);
        VOZ = b.comment("Escuchar por Simple Voice Chat (el audio se envia a Google)").define("voz", true);
        SPEC = b.build();
    }
}
