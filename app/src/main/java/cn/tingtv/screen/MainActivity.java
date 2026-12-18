package cn.tingtv.screen;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.graphics.Color;
import android.media.*;
import java.util.*;
import static android.view.KeyEvent.*;

public class MainActivity extends Activity {
    FrameLayout stage;
    Guide guide;
    Watch watch;
    SharedPreferences prefs;
    List<Channel> all;
    final ArrayList<Channel> favorites = new ArrayList<>(), recent = new ArrayList<>();
    private long lastBack;
    private boolean holding, longHandled;
    private final Runnable longPress = () -> {
        if (holding && !longHandled && watch == null && !guide.tabFocus && guide.current() != null) {
            longHandled = true;
            toggle(guide.current());
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("home",MODE_PRIVATE);
        all = Channel.read(this);
        loadList("stars",favorites);
        loadList("history",recent);
        stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.BLACK);
        guide = new Guide(this);
        stage.addView(guide);
        setContentView(stage);
        guide.requestFocus();
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        immersive();
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive();
    }
    void loadList(String key,List<Channel> list) {
        for(String id:prefs.getString(key,"").split(",")) {
            for(Channel c:all) if (c.id.equals(id)) { list.add(c); break; }
        }
    }
    void saveList(String key,List<Channel> list) {
        StringBuilder b = new StringBuilder();
        for(Channel c:list) b.append(c.id).append(',');
        prefs.edit().putString(key,b.toString()).apply();
    }
    void remember(Channel c) {
        recent.remove(c);
        recent.add(0,c);
        if(recent.size()>12) recent.remove(12);
        saveList("history",recent);
        prefs.edit().putString("last",c.id).apply();
    }
    void toggle(Channel c) {
        boolean removed = favorites.remove(c);
        if (!removed) favorites.add(c);
        saveList("stars",favorites);
        String msg=removed?"已取消收藏":"已收藏  " + c.title();
        if(watch!=null) watch.notice(msg);
        else { guide.refresh(c); guide.notice(msg); }
    }
    void play() {
        if(guide.current()==null || watch!=null) return;
        lastBack=0;
        guide.setVisibility(View.GONE);
        watch=new Watch(this, new ArrayList<>(guide.items),guide.index);
        stage.addView(watch);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        watch.start();
    }
    void closeWatch() {
        if(watch==null)return;
        Watch old=watch;
        watch=null;
        old.release();
        stage.removeView(old);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        guide.refresh(old.channel());
        guide.setVisibility(View.VISIBLE);
        guide.requestFocus();
        immersive();
    }
    @Override public void onBackPressed() {
        if(watch!=null) {watch.back();return;}
        if(!guide.tabFocus){ guide.tabFocus=true;guide.invalidate();return; }
        long now=SystemClock.uptimeMillis();
        if(lastBack>0 && now-lastBack<2200) finish();
        else {lastBack=now;guide.notice("再按一次返回键退出");}
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k=e.getKeyCode();
        boolean ok=k==KEYCODE_DPAD_CENTER || k==KEYCODE_ENTER || k==KEYCODE_NUMPAD_ENTER;
        boolean down=e.getAction()==ACTION_DOWN;
        if(k==KEYCODE_BACK || k==KEYCODE_ESCAPE) {
            if(down && e.getRepeatCount()==0) onBackPressed();
            return true;
        }
        if(ok && !down && holding) {
            holding=false;
            stage.removeCallbacks(longPress);
            if(!longHandled && watch==null) guide.enter();
            return true;
        }
        if(watch!=null && watch.handle(e))return true;
        if(watch==null) {
            if(ok) {
                if(down && e.getRepeatCount()==0) {
                    holding=true;longHandled=false;
                    stage.postDelayed(longPress,ViewConfiguration.getLongPressTimeout());
                } else if(down && e.isLongPress()) {
                    stage.removeCallbacks(longPress);
                    longPress.run();
                }
                return true;
            }
            if(down && !holding && guide.handle(k,e.getRepeatCount())) {lastBack=0;return true;}
        }
        return super.dispatchKeyEvent(e);
    }
    @Override protected void onPause() {
        holding=false;
        stage.removeCallbacks(longPress);
        super.onPause();
    }
    @Override protected void onStop() { closeWatch(); super.onStop(); }
    @Override protected void onDestroy() { closeWatch();super.onDestroy(); }
}
