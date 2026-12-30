package cn.vv5.shanlan;

import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Bundle;
import java.util.Locale;
import java.util.regex.Pattern;

/** Only text from the selected MediaSession. No URI fetching or persistence. */
final class SharedLyrics {
    private static final Pattern TIME = Pattern.compile("\\[\\d{1,3}:\\d{1,2}(?:[.:,]\\d{1,3})?\\]");
    private static final Pattern KEYS = Pattern.compile("(?:current|now|sync|synced|timed|raw|song|track|music|display|original|scroll|dynamic|playing|play|extra|key|full|media|plain)*(?:lyrics?|lrc)(?:text|content|line|str|string|data|lines|lrc|current|raw|synced|sync|original|plain)?");
    private static boolean matches(String key) {
        if (key == null || key.length() > 180) return false;
        String k=key.toLowerCase(Locale.ROOT);
        if (!k.contains("lyric") && !k.contains("lrc")) return false;
        int cut=Math.max(k.lastIndexOf('.'),k.lastIndexOf(':'));
        return KEYS.matcher(k.substring(cut+1).replace("_","").replace("-","")).matches();
    }
    private static String text(CharSequence v) {
        if (v==null || v.length()>65536) return "";
        String s=v.toString().trim();
        if (s.isEmpty() || s.contains("://") || s.startsWith("/") || s.startsWith("file:")
            || s.startsWith("{") || s.startsWith("<") || s.matches("[0-9]+")) return "";
        return s;
    }
    static boolean timed(String s) {return !s.isEmpty() && TIME.matcher(s).find();}
    private static String best(MediaMetadata m, Bundle b) {
        if (m==null && b==null) return "";
        String candidate="";
        try {
            int n=0;
            for (String key : m!=null?m.keySet():b.keySet()) {
                if (++n>180) break;
                if (!matches(key)) continue;
                try {
                    String s=text(m!=null?m.getText(key):b.getCharSequence(key));
                    if (timed(s)) return s;
                    if (s.length()>candidate.length()) candidate=s;
                } catch (RuntimeException ignored) {}
            }
        } catch (RuntimeException ignored) {}
        return candidate;
    }
    static String metadata(MediaMetadata m) {
        if (m==null) return "";
        String s=best(m,null);
        if (timed(s)) return s;
        try {
            String d=text(m.getText(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION));
            if (timed(d)) return d;
            String extra=best(null,m.getDescription().getExtras());
            if (timed(extra) || s.isEmpty()) return extra;
        } catch (RuntimeException ignored) {}
        return s;
    }
    static String session(MediaController c) {
        try {return c==null?"":best(null,c.getExtras());}
        catch (RuntimeException ignored) {return "";}
    }
    static String state(PlaybackState p) {
        try {return p==null?"":best(null,p.getExtras());}
        catch (RuntimeException ignored) {return "";}
    }
    static String report(MediaController c,MediaMetadata m,PlaybackState p) {
        String[] sources={metadata(m),session(c),state(p)};
        String[] labels={"曲目信息","会话","播放状态"};
        StringBuilder status=new StringBuilder();
        for(int i=0;i<sources.length;i++) if(!sources[i].isEmpty()){
            if(status.length()>0)status.append("、");
            status.append(labels[i]).append(timed(sources[i])?"(带时间)":"(文本)");
        }
        return status.length()==0?"未收到":status.toString();
    }
}
