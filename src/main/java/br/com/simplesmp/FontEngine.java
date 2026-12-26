package br.com.simplesmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import java.util.Locale;
import java.text.Normalizer;

/** Native Unicode typography for the SimpleSMP interface; no client pack is required. */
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
        if (id.equals("clean") || id.equals("normal") || id.equals("custom")) return cp;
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
        if (id.equals("italic")) {
            if(cp>='A'&&cp<='Z') return 0x1D434+(cp-'A');
            if(cp>='a'&&cp<='z') return 0x1D44E+(cp-'a');
            return cp;
        }
        if (id.equals("double")) {
            if(cp>='A'&&cp<='Z') {
                int mapped = 0x1D538+(cp-'A');
                if (cp == 'C') mapped = 0x2102;
                else if (cp == 'H') mapped = 0x210D;
                else if (cp == 'N') mapped = 0x2115;
                else if (cp == 'P') mapped = 0x2119;
                else if (cp == 'Q') mapped = 0x211A;
                else if (cp == 'R') mapped = 0x211D;
                else if (cp == 'Z') mapped = 0x2124;
                return mapped;
            }
            if(cp>='a'&&cp<='z') return 0x1D552+(cp-'a');
            if(cp>='0'&&cp<='9') return 0x1D7D8+(cp-'0');
            return cp;
        }
        if (id.equals("mono") || id.equals("monospace")) {
            if(cp>='A'&&cp<='Z') return 0x1D670+(cp-'A');
            if(cp>='a'&&cp<='z') return 0x1D68A+(cp-'a');
            if(cp>='0'&&cp<='9') return 0x1D7F6+(cp-'0');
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
