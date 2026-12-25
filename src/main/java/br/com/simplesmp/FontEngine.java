package br.com.simplesmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.Locale;
import java.text.Normalizer;

/** Unicode typography ported from PumpkinMC; no client resource pack is required. */
final class FontEngine {
    private final SimpleSmp plugin;
    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    String transform(String input) {
        if (input == null || input.isEmpty()) return "";
        String id = plugin.font == null ? "smallcaps" : plugin.font.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(input.length() + 8);
        input.codePoints().forEach(cp -> {
            if (id.equals("smallcaps") && cp > 127 && Character.isLetter(cp)) {
                String decomposed = Normalizer.normalize(new String(Character.toChars(cp)), Normalizer.Form.NFD);
                decomposed.codePoints().forEach(part -> out.appendCodePoint(map(part, id)));
            } else {
                out.appendCodePoint(map(cp, id));
            }
        });
        return out.toString();
    }

    private static int map(int cp,String id) {
        if (id.equals("clean") || id.equals("normal") || id.equals("custom") || id.equals("mono") || id.equals("monospace") || id.equals("italic")) return cp;
        if (id.equals("runic") || id.equals("gothic")) {
            if(cp>='A'&&cp<='Z') return 0x1D56C+(cp-'A');
            if(cp>='a'&&cp<='z') return 0x1D586+(cp-'a');
            return cp;
        }
        if (id.equals("bold") || id.equals("serifbold") || id.equals("serif") || id.equals("elegant")) {
            if(cp>='A'&&cp<='Z') return 0x1D400+(cp-'A');
            if(cp>='a'&&cp<='z') return 0x1D41A+(cp-'a');
            if(cp>='0'&&cp<='9') return 0x1D7CE+(cp-'0');
            return cp;
        }
        return switch(Character.toLowerCase(cp)) {
            case 'a'->'ᴀ';case 'b'->'ʙ';case 'c'->'ᴄ';case 'd'->'ᴅ';case 'e'->'ᴇ';
            case 'f'->'ғ';case 'g'->'ɢ';case 'h'->'ʜ';case 'i'->'ɪ';case 'j'->'ᴊ';
            case 'k'->'ᴋ';case 'l'->'ʟ';case 'm'->'ᴍ';case 'n'->'ɴ';case 'o'->'ᴏ';
            case 'p'->'ᴘ';case 'q'->'ǫ';case 'r'->'ʀ';case 's'->'ꜱ';case 't'->'ᴛ';
            case 'u'->'ᴜ';case 'v'->'ᴠ';case 'w'->'ᴡ';case 'x'->'ˣ';case 'y'->'ʏ';
            case 'z'->'ᴢ';default->cp;
        };
    }

    Component component(String input) {
        return LegacyComponentSerializer.legacySection().deserialize(input == null ? "" : input);
    }
}
