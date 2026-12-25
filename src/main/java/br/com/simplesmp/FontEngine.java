package br.com.simplesmp;

import org.bukkit.entity.Player;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Real bitmap-font pack generator plus a Unicode fallback catalog. */
final class FontEngine {
    private final SimpleSmp plugin;
    private final Set<UUID> packSent = new HashSet<>();\n    private boolean generated;
    FontEngine(SimpleSmp plugin){this.plugin=plugin;}

    String transform(String input){
        if(input==null||input.isEmpty())return "";
        String mode=plugin.font==null?"pixel":plugin.font.toLowerCase(Locale.ROOT);
        if(mode.equals("pixel")||mode.equals("custom")||mode.equals("clean")||mode.equals("default"))return input;
        StringBuilder out=new StringBuilder(input.length());
        for(int i=0;i<input.length();){
            char c=input.charAt(i);
            if(c=='§'&&i+1<input.length()){out.append(c).append(input.charAt(i+1));i+=2;continue;}
            int cp=input.codePointAt(i);i+=Character.charCount(cp);
            if(cp>='a'&&cp<='z'){
                int n=cp-'a';
                switch(mode){
                    case "bold" -> out.appendCodePoint(0x1D41A+n);
                    case "italic" -> out.appendCodePoint(0x1D44E+n);
                    case "monospace","mono" -> out.appendCodePoint(0x1D68A+n);
                    case "smallcaps","small-caps" -> out.append("ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ".charAt(n));
                    default -> out.appendCodePoint(cp);
                }
            }else out.appendCodePoint(cp);
        }
        return out.toString();
    }

    void generatePack(){
        try{
            Path dir=plugin.getDataFolder().toPath().resolve("generated-pack");
            Path texture=dir.resolve("assets/simplesmp/textures/font/pixel.png");
            Path fontJson=dir.resolve("assets/simplesmp/font/default.json");
            Files.createDirectories(texture.getParent());Files.createDirectories(fontJson.getParent());
            BufferedImage atlas=new BufferedImage(128,48,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=atlas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(new Font(Font.MONOSPACED,Font.BOLD,8));g.setColor(java.awt.Color.WHITE);
            StringBuilder rows=new StringBuilder("[");
            for(int row=0;row<6;row++){
                if(row>0)rows.append(',');
                rows.append('"');
                for(int col=0;col<16;col++){
                    int cp=32+row*16+col; char ch=(char)cp;
                    // Keep the provider JSON valid; unsupported JSON control glyphs map to blank.
                    char mapped=(ch=='"'||ch=='\\'||cp==127)?' ':ch;
                    rows.append(mapped);
                    if(!Character.isWhitespace(ch)&&mapped==ch)g.drawString(String.valueOf(ch),col*8,row*8+7);
                }
                rows.append('"');
            }
            rows.append(']');g.dispose();ImageIO.write(atlas,"png",texture.toFile());
            String json="{\"providers\":[{\"type\":\"bitmap\",\"file\":\"simplesmp:font/pixel.png\",\"ascent\":7,\"height\":8,\"chars\":"+rows+"}]}";
            Files.writeString(fontJson,json,StandardCharsets.UTF_8);
            int packFormat=plugin.configCache==null?64:plugin.configCache.resourcePackFormat;
            Path mcmeta=dir.resolve("pack.mcmeta");
            Files.writeString(mcmeta,"{\"pack\":{\"pack_format\":"+packFormat+",\"description\":\"SimpleSMP Pixel Font\"}}",StandardCharsets.UTF_8);
            Path zip=plugin.getDataFolder().toPath().resolve("SimpleSMP-ResourcePack.zip");
            try(ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(zip))){
                try(var stream=Files.walk(dir)){for(Path file:stream.filter(Files::isRegularFile).toList()){
                    String name=dir.relativize(file).toString().replace('\\','/');
                    out.putNextEntry(new ZipEntry(name));Files.copy(file,out);out.closeEntry();
                }}
            }
            plugin.getLogger().info("Resource pack bitmap gerado: "+zip);\n            generated=true;
        }catch(Exception ex){plugin.getLogger().warning("Falha ao gerar resource pack de fontes: "+ex.getMessage());}
    }

    net.kyori.adventure.text.Component component(String input){\n        var component=net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(input==null?"":input);\n        String mode=plugin.font==null?"pixel":plugin.font.toLowerCase(Locale.ROOT);\n        if(mode.equals("pixel")||mode.equals("custom")) component=component.font(net.kyori.adventure.key.Key.key("simplesmp","default"));\n        return component;\n    }\n\n    void offerPack(Player player){
        String url=plugin.configCache==null?"":plugin.configCache.resourcePackUrl;
        if(url==null||url.isBlank()||!packSent.add(player.getUniqueId()))return;
        try{player.setResourcePack(url);}
        catch(IllegalArgumentException ex){packSent.remove(player.getUniqueId());plugin.getLogger().warning("URL de resource pack inválida: "+ex.getMessage());}
    }
}
