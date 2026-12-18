package cn.tingtv.screen;

import android.content.*;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.KeyEvent.*;

final class Watch extends FrameLayout {
    final MainActivity home;
    final ArrayList<Channel> queue;
    final Panel panel;
    int index, option;
    boolean bundled, second, original;
    private boolean loading, menu, pointer, automaticMenu;
    private String problem="";
    private float px=640,py=360;
    private Screens browser;
    private final Runnable timeout = () -> {
        if(loading) failed("还没有检测到画面，可继续等待或切换内核");
    };
    private final Runnable hideTitle = () -> {
        if(!menu && !pointer && !loading)panelVisible(false);
    };
    private final Runnable launch = this::start;
    Watch(MainActivity a,ArrayList<Channel> list,int current){
        super(a);home=a;queue=list;index=current;
        bundled=home.prefs.contains("bundled") ? home.prefs.getBoolean("bundled",true) : Screens.preferBundled();
        panel=new Panel(a);panel.setFocusableInTouchMode(true);addView(panel);panel.requestFocus();
        setBackgroundColor(Color.BLACK);
    }
    Channel channel(){return queue.get(index);}
    void notice(String text){panel.notice(text);}
    void panelVisible(boolean show){panel.visible=show;panel.invalidate();}
    void start(){
        release();
        loading=true;original=pointer=menu=automaticMenu=false;
        problem="";option=0;panelVisible(true);
        browser=new Screens(this,channel().url(second));
        postDelayed(timeout,30000);
        browser.open(bundled);
    }
    void status(String s){
        if("playing".equals(s)){
            if(loading||!problem.isEmpty()){
                home.remember(channel());
                removeCallbacks(timeout);
                loading=false;problem="";
                if(automaticMenu){menu=false;automaticMenu=false;}
                panel.invalidate();removeCallbacks(hideTitle);postDelayed(hideTitle,2600);
            }
        } else if("error".equals(s) && problem.isEmpty())failed("官网播放器未能播放，可查看原页提示或切换内核");
    }
    void failed(String message){
        loading=false;removeCallbacks(timeout);
        problem=message;
        removeCallbacks(hideTitle);
        if(!pointer&&!menu){menu=true;automaticMenu=true;option=1;}
        panelVisible(true);
    }
    void release(){
        removeCallbacks(timeout);removeCallbacks(hideTitle);removeCallbacks(launch);
        if(browser!=null){browser.release();browser=null;}
    }
    void next(int delta){
        if(queue.size()==1){notice("本组只有一个频道");return;}
        release();index=(index+queue.size()+delta)%queue.size();
        second=false;menu=pointer=original=false;problem="";loading=true;panelVisible(true);
        postDelayed(launch,340);
    }
    void back(){
        if(pointer){pointer=false;original=false;menu=true;option=0;panelVisible(true);}
        else if(menu){menu=false;automaticMenu=false;panelVisible(false);}
        else home.closeWatch();
    }
    String[] choices(){
        ArrayList<String> choices=new ArrayList<>();
        choices.add("继续观看");
        if(channel().backup!=null)choices.add(second?"换央视频":"换央视网");
        choices.add(bundled?"用系统内核":"用内置内核");
        choices.add("重试");choices.add("官网原页");
        choices.add(home.favorites.contains(channel())?"取消收藏":"收藏");
        choices.add("外部打开");
        return choices.toArray(new String[0]);
    }
    private void pick(){
        automaticMenu=false;
        switch(choices()[option]){
            case "继续观看":back();break;
            case "换央视网":case "换央视频":second=!second;start();break;
            case "用系统内核":case "用内置内核":
                bundled=!bundled;home.prefs.edit().putBoolean("bundled",bundled).apply();
                start();break;
            case "重试":start();break;
            case "官网原页":
                menu=false;pointer=original=true;px=640;py=360;panel.invalidate();break;
            case "收藏":case "取消收藏":home.toggle(channel());panel.invalidate();break;
            case "外部打开":
                try{home.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(channel().url(second))).addCategory(Intent.CATEGORY_BROWSABLE));}
                catch(ActivityNotFoundException ex){notice("未找到可用的外部浏览器");}
                break;
        }
    }
    private void tap(){
        if(browser==null || browser.content()==null)return;
        View v=browser.content();
        float left=panel.x0+px*panel.scale,top=panel.y0+py*panel.scale;
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(now,now+action*60,action,left,top,0);
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            v.dispatchTouchEvent(event);event.recycle();
        }
    }
    boolean handle(KeyEvent e){
        int k=e.getKeyCode(),rep=e.getRepeatCount();
        boolean ok=k==KEYCODE_DPAD_CENTER||k==KEYCODE_ENTER||k==KEYCODE_NUMPAD_ENTER;
        boolean up=k==KEYCODE_DPAD_UP||k==KEYCODE_CHANNEL_UP;
        boolean down=k==KEYCODE_DPAD_DOWN||k==KEYCODE_CHANNEL_DOWN;
        boolean left=k==KEYCODE_DPAD_LEFT,right=k==KEYCODE_DPAD_RIGHT;
        if(!ok&&!up&&!down&&!left&&!right&&k!=KEYCODE_MENU)return false;
        if(e.getAction()!=KeyEvent.ACTION_DOWN)return true;
        if(rep!=0 && (ok||k==KEYCODE_MENU))return true;
        if(pointer){
            if(ok)tap();
            else if(k==KEYCODE_MENU)back();
            else{
                float inc=rep>4?28:13;
                px=Math.max(6,Math.min(1273,px+(left?-inc:right?inc:0)));
                py=Math.max(6,Math.min(713,py+(up?-inc:down?inc:0)));
                panel.invalidate();
            }
            return true;
        }
        if(rep>0&&rep%4!=0)return true;
        if(menu){
            automaticMenu=false;
            if(ok)pick();
            else if(k==KEYCODE_MENU)back();
            else {
                int n=choices().length;
                option=(option+(left||up?-1:1)+n)%n;panel.invalidate();
            }
        } else if(up||down) next(up?-1:1);
        else if(ok||k==KEYCODE_MENU){
            menu=true;option=0;automaticMenu=false;panelVisible(true);
        } else {
            panelVisible(true); removeCallbacks(hideTitle);postDelayed(hideTitle,3000);
        }
        return true;
    }
    private final class Panel extends Ink {
        boolean visible=true;
        Panel(MainActivity a){super(a);}
        @Override void drawScreen(){
            if(pointer) {
                if(!original)return;
                rect(290,py>610?22:642,700,50,25,0xd7091929);
                mid("方向键移动光标      确定点击      返回退出原页",640,py>610?47:667,20,WHITE,HEAVY);
                dot(px,py,10,0xcc07131d); dot(px,py,7,0xffffffff); dot(px,py,4,0xff009679);
                return;
            }
            if(!visible)return;
            gradient(0,menu?435:532,1280,menu?285:188,0,new LinearGradient(0,menu?435:532,0,menu?615:715,0x00000710,0xf506101d,Shader.TileMode.CLAMP));
            int yy=menu?522:615;
            rect(60,yy-16,5,34,2.5f,MINT);
            label(channel().title(),84,yy,32,WHITE,STRONG);
            right((second?"央视网":"央视频")+"   ·   "+(bundled?"内置内核":"系统内核"),1216,yy,20,LIGHT,HEAVY);
            if(!menu){
                label(loading?"正在打开官方直播页…":"上下键换台     确定键打开菜单     返回键选台",84,yy+48,20,0xffd0e2eb,HEAVY);
                if(loading)right("确定键打开菜单",1216,yy+48,20,WHITE,HEAVY);
                return;
            }
            String hint=problem.isEmpty()?"左右键选择，确定键执行。需要操作网页时，请选「官网原页」":problem;
            label(hint,84,570,20,problem.isEmpty()?LIGHT:0xffffd790,HEAVY);
            String[] buttons=choices();
            float step=1170f/buttons.length;
            for(int i=0;i<buttons.length;i++){
                float x=60+i*step;
                boolean chosen=i==option;
                rect(x,609,step-12,64,15,chosen?MINT:0xff1c2d40);
                mid(buttons[i],x+(step-12)/2,641,22,chosen?DARK:WHITE,HEAVY);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if(pointer)return false;
            if(e.getAction()==MotionEvent.ACTION_UP) {
                float x=(e.getX()-x0)/scale,y=(e.getY()-y0)/scale;
                if(menu && y>600 && y<684 && x>60 && x<1230){
                    option=(int)((x-60)/(1170f/choices().length));pick();
                }else if(menu)back();else{menu=true;option=0;panelVisible(true);}
            }
            return true;
        }
    }
}
