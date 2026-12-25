package br.com.simplesmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Locale;
import java.util.Map;

/**
 * Client-independent typography. Uses Unicode code points (not UTF-16 char indexes),
 * so supplementary mathematical alphabets are never split into invalid surrogate halves.
 * Actual glyph coverage depends on the player's Minecraft client font.
 */
final class FontEngine {
    private static final Map<String, String> LOWER = Map.of(
        "bold", "𝐚𝐛𝐜𝐝𝐞𝐟𝐠𝐡𝐢𝐣𝐤𝐥𝐦𝐧𝐨𝐩𝐪𝐫𝐬𝐭𝐮𝐯𝐰𝐱𝐲𝐳",
        "italic", "𝑎𝑏𝑐𝑑𝑒𝑓𝑔ℎ𝑖𝑗𝑘𝑙𝑚𝑛𝑜𝑝𝑞𝑟𝑠𝑡𝑢𝑣𝑤𝑥𝑦𝑧",
        "bolditalic", "𝒂𝒃𝒄𝒅𝒆𝒇𝒈𝒉𝒊𝒋𝒌𝒍𝒎𝒏𝒐𝒑𝒒𝒓𝒔𝒕𝒖𝒗𝒘𝒙𝒚𝒛",
        "monospace", "𝚊𝚋𝚌𝚍𝚎𝚏𝚐𝚑𝚒𝚓𝚔𝚕𝚖𝚗𝚘𝚙𝚚𝚛𝚜𝚝𝚞𝚟𝚠𝚡𝚢𝚣",
        "double", "𝕒𝕓𝕔𝕕𝕖𝕗𝕘𝕙𝕚𝕛𝕜𝕝𝕞𝕟𝕠𝕡𝕢𝕣𝕤𝕥𝕦𝕧𝕨𝕩𝕪𝕫",
        "smallcaps", "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ",
        "pixel", "ａｂｃｄｅｆｇｈｉｊｋｌｍｎｏｐｑｒｓｔｕｖｗｘｙｚ",
        "elegant", "𝒶𝒷𝒸𝒹𝑒𝒻𝑔𝒽𝒾𝒿𝓀𝓁𝓂𝓃𝑜𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏",
        "techno", "𝗮𝗯𝗰𝗱𝗲𝗳𝗴𝗵𝗶𝗷𝗸𝗹𝗺𝗻𝗼𝗽𝗾𝗿𝘀𝘁𝘂𝘃𝘄𝘅𝘆𝘇",
        "mono", "𝚊𝚋𝚌𝚍𝚎𝚏𝚐𝚑𝚒𝚓𝚔𝚕𝚖𝚗𝚘𝚙𝚚𝚛𝚜𝚝𝚞𝚟𝚠𝚡𝚢𝚣"
    );
    private static final Map<String, String> UPPER = Map.of(
        "bold", "𝐀𝐁𝐂𝐃𝐄𝐅𝐆𝐇𝐈𝐉𝐊𝐋𝐌𝐍𝐎𝐏𝐐𝐑𝐒𝐓𝐔𝐕𝐖𝐗𝐘𝐙",
        "italic", "𝐴𝐵𝐶𝐷𝐸𝐹𝐺𝐻𝐼𝐽𝐾𝐿𝑀𝑁𝑂𝑃𝑄𝑅𝑆𝑇𝑈𝑉𝑊𝑋𝑌𝑍",
        "bolditalic", "𝑨𝑩𝑪𝑫𝑬𝑭𝑮𝑯𝑰𝑱𝑲𝑳𝑴𝑵𝑶𝑷𝑸𝑹𝑺𝑻𝑼𝑽𝑾𝑿𝒀𝒁",
        "monospace", "𝙰𝙱𝙲𝙳𝙴𝙵𝙶𝙷𝙸𝙹𝙺𝙻𝙼𝙽𝙾𝙿𝚀𝚁𝚂𝚃𝚄𝚅𝚆𝚇𝚈𝚉",
        "double", "𝔸𝔹ℂ𝔻𝔼𝔽𝔾ℍ𝕀𝕁𝕂𝕃𝕄ℕ𝕆ℙℚℝ𝕊𝕋𝕌𝕍𝕎𝕏𝕐ℤ",
        "smallcaps", "ABCDEFGHIJKLMNOPQRSTUVWXYZ",
        "pixel", "ＡＢＣＤＥＦＧＨＩＪＫＬＭＮＯＰＱＲＳＴＵＶＷＸＹＺ",
        "elegant", "𝒜𝐵𝒞𝒟𝐸𝐹𝒢𝐻𝐼𝒥𝒦𝐿𝑀𝒩𝒪𝒫𝒬𝑅𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵",
        "techno", "𝗔𝗕𝗖𝗗𝗘𝗙𝗚𝗛𝗜𝗝𝗞𝗟𝗠𝗡𝗢𝗣𝗤𝗥𝗦𝗧𝗨𝗩𝗪𝗫𝗬𝗭",
        "mono", "𝙰𝙱𝙲𝙳𝙴𝙵𝙶𝙷𝙸𝙹𝙺𝙻𝙼𝙽𝙾𝙿𝚀𝚁𝚂𝚃𝚄𝚅𝚆𝚇𝚈𝚉"
    );
    private static final Map<String, String> DIGITS = Map.of(
        "bold", "𝟎𝟏𝟐𝟑𝟒𝟓𝟔𝟕𝟖𝟗",
        "monospace", "𝟶𝟷𝟸𝟹𝟺𝟻𝟼𝟽𝟾𝟿",
        "double", "𝟘𝟙𝟚𝟛𝟜𝟝𝟞𝟟𝟠𝟡",
        "pixel", "０１２３４５６７８９",
        "techno", "𝟬𝟭𝟮𝟯𝟰𝟱𝟲𝟳𝟴𝟵",
        "mono", "𝟶𝟷𝟸𝟹𝟺𝟻𝟼𝟽𝟾𝟿"
    );
    private static final Map<String, int[]> LOWER_CP = codePointMaps(LOWER);
    private static final Map<String, int[]> UPPER_CP = codePointMaps(UPPER);
    private static final Map<String, int[]> DIGIT_CP = codePointMaps(DIGITS);

    private final SimpleSmp plugin;
    FontEngine(SimpleSmp plugin) { this.plugin = plugin; }

    private static Map<String, int[]> codePointMaps(Map<String, String> source) {
        return source.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
            Map.Entry::getKey, e -> e.getValue().codePoints().toArray()));
    }

    String transform(String input) {
        if (input == null || input.isEmpty()) return "";
        String mode = plugin.font == null ? "clean" : plugin.font.toLowerCase(Locale.ROOT);
        mode = switch (mode) {
            case "custom" -> "pixel";
            case "normal", "default", "clean" -> "clean";
            case "runic", "small-caps" -> "smallcaps";
            case "mono" -> "monospace";
            default -> mode;
        };
        int[] lower = LOWER_CP.get(mode), upper = UPPER_CP.get(mode), digits = DIGIT_CP.get(mode);
        if (lower == null || upper == null) return input;
        StringBuilder out = new StringBuilder(input.length() + 8);
        for (int i = 0; i < input.length();) {
            char ch = input.charAt(i);
            if (ch == '§' && i + 1 < input.length()) {
                out.append(ch).append(input.charAt(i + 1)); i += 2; continue;
            }
            int cp = input.codePointAt(i);
            i += Character.charCount(cp);
            if (cp >= 'a' && cp <= 'z') out.appendCodePoint(lower[cp - 'a']);
            else if (cp >= 'A' && cp <= 'Z') out.appendCodePoint(upper[cp - 'A']);
            else if (cp >= '0' && cp <= '9' && digits != null) out.appendCodePoint(digits[cp - '0']);
            else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    Component component(String input) {
        return LegacyComponentSerializer.legacySection().deserialize(transform(input == null ? "" : input));
    }

    /** Source-only mode never creates or sends a resource pack. */
    void generatePack() { }
    void forget(org.bukkit.entity.Player player) { }
    void offerPack(org.bukkit.entity.Player player) { }
}
