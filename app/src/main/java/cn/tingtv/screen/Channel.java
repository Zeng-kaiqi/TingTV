package cn.tingtv.screen;

import android.content.Context;
import java.io.*;
import java.util.*;

final class Channel {
    final int group;
    final String name, detail, id, backup;

    private Channel(String[] row) {
        group = Integer.parseInt(row[0]);
        name = row[1];
        detail = row[2];
        id = row[3];
        backup = row[4].equals("-") ? null : "https://tv.cctv.com/live/" + row[4] + "/";
    }
    String url(boolean second) {
        return second && backup != null ? backup : "https://www.yangshipin.cn/tv/home?pid=" + id;
    }
    String title() { return name + (group == 1 ? "" : "  " + detail); }

    static List<Channel> read(Context c) {
        List<Channel> result = new ArrayList<>();
        try (BufferedReader b = new BufferedReader(new InputStreamReader(c.getAssets().open("channels.tsv"),"UTF-8"))) {
            for (String s; (s=b.readLine())!=null;) {
                String[] parts=s.split("\t");
                if(parts.length==5) result.add(new Channel(parts));
            }
        } catch(IOException e) { throw new IllegalStateException(e); }
        return result;
    }
}
