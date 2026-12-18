package cn.tingtv.screen;

import android.graphics.*;
import android.view.*;
import java.util.*;
import static android.view.KeyEvent.*;

final class Guide extends Ink {
    final String[] tabs={"央视","卫视","更多","收藏","最近"};
    final ArrayList<Channel> items = new ArrayList<>();
    int group,index;
    boolean tabFocus;
    static final int PAGE=12, COLS=3;
    private final Runnable minute = new Runnable(){
        @Override public void run(){ invalidate();postDelayed(this,60000-System.currentTimeMillis()%60000); }
    };
    Guide(MainActivity a){
        super(a);setFocusableInTouchMode(true);setBackgroundColor(0xff09111d);
        String last=a.prefs.getString("last","");
        Channel focus=null;
        for(Channel c:a.all) if(c.id.equals(last)){focus=c;group=c.group;}
        refresh(focus);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(minute);}
    @Override protected void onDetachedFromWindow(){removeCallbacks(minute);super.onDetachedFromWindow();}
    Channel current(){return items.isEmpty()?null:items.get(index);}
    void refresh(Channel focus) {
        items.clear();
        if(group==3) items.addAll(home.favorites);
        else if(group==4) items.addAll(home.recent);
        else for(Channel c:home.all) if(c.group==group) items.add(c);
        if(focus!=null && items.contains(focus))index=items.indexOf(focus);
        index=Math.max(0,Math.min(index,items.size()-1));
        if(items.isEmpty())tabFocus=true;
        invalidate();
    }
    void tab(int i) {group=(i+tabs.length)%tabs.length;index=0;tabFocus=true;refresh(null);}
    void enter(){if(items.isEmpty())return;if(tabFocus){tabFocus=false;invalidate();}else home.play();}
    boolean handle(int k,int repeats) {
        if(repeats>0 && repeats%3!=0)return true;
        if(k==KEYCODE_MENU){if(!tabFocus && current()!=null)home.toggle(current());return true;}
        if(tabFocus){
            switch(k){
                case KEYCODE_DPAD_LEFT:tab(group-1);break;
                case KEYCODE_DPAD_RIGHT:tab(group+1);break;
                case KEYCODE_DPAD_DOWN:enter();break;
                default:return false;
            }
        } else {
            int last=items.size()-1;
            switch(k) {
                case KEYCODE_DPAD_LEFT:if(index%COLS==0){tabFocus=true;}else index--;break;
                case KEYCODE_DPAD_RIGHT:if(index<last) index++;break;
                case KEYCODE_DPAD_UP:if(index<COLS)tabFocus=true;else index-=COLS;break;
                case KEYCODE_DPAD_DOWN:if((index/COLS)<last/COLS)index=Math.min(last,index+COLS);break;
                case KEYCODE_PAGE_UP:case KEYCODE_CHANNEL_UP:index=Math.max(0,index-PAGE);break;
                case KEYCODE_PAGE_DOWN:case KEYCODE_CHANNEL_DOWN:index=Math.min(last,index+PAGE);break;
                default:return false;
            }
        }
        invalidate();return true;
    }
    float beginX,beginY;
    @Override public boolean onTouchEvent(MotionEvent e){
        if(scale==0)return false;
        float x=(e.getX()-x0)/scale,y=(e.getY()-y0)/scale;
        if(e.getAction()==MotionEvent.ACTION_DOWN){beginX=x;beginY=y;}
        if(e.getAction()==MotionEvent.ACTION_UP) {
            if(Math.abs(y-beginY)>60 && !items.isEmpty()){
                tabFocus=false;handle(y<beginY?KEYCODE_PAGE_DOWN:KEYCODE_PAGE_UP,0);
            } else if(y<103 && x>=276 && x<976)tab((int)((x-276)/140));
            else if(y>=154 && y<608 && !items.isEmpty()){
                if(x>=480 && x<1230) {
                    int i=index/PAGE*PAGE+((int)y-154)/116*COLS+((int)x-480)/250;
                    if(i>=items.size())return true;
                    index=i;
                }
                tabFocus=false;invalidate();
                if(e.getEventTime()-e.getDownTime()>600) home.toggle(current()); else enter();
            }
        }
        return true;
    }
    @Override void drawScreen() {
        gradient(0,0,1280,720,0,new RadialGradient(120,110,1100,0xff16303b,0xff090f1b,Shader.TileMode.CLAMP));
        mark(56,39);label("映台",119,57,33,WHITE,STRONG);
        for(int i=0;i<tabs.length;i++){
            int x=346+i*140;
            boolean sel=group==i, on=sel && tabFocus;
            if(on)rect(x-57,31,114,52,26,MINT);
            mid(tabs[i],x,57,25,on?DARK:sel?MINT:LIGHT,sel?STRONG:HEAVY);
            if(sel&&!tabFocus)rect(x-13,86,26,4,2,MINT);
        }
        right(clock(),1224,56,28,WHITE,HEAVY);
        Channel ch=current();
        label(new String[]{"央视频道","地方卫视","教育与外语","我的收藏","最近观看"}[group],484,124,22,WHITE,HEAVY);
        if(ch!=null) {
            int pages=(items.size()+PAGE-1)/PAGE;
            String count=items.size()+" 个频道";
            label(count,615,125,18,LIGHT,Typeface.DEFAULT);
            if(pages>1){
                right((index/PAGE+1)+"  /  "+pages,1224,125,18,LIGHT,HEAVY);
                for(int j=0;j<pages;j++)rect(1144-(pages-j)*25,123,19,4,2,j==index/PAGE?MINT:0xff384a5b);
            }
        }
        poster(ch);
        if(ch==null) {
            star(850,320,37,MINT,false);
            mid(group==3?"还没有收藏频道":"还没有观看记录",850,400,28,WHITE,HEAVY);
            mid(group==3?"在频道上长按确定键即可收藏":"在上方选择央视或卫视，按确定键观看",850,454,21,LIGHT,Typeface.DEFAULT);
        }
        for(int i=index/PAGE*PAGE;i<items.size() && i<(index/PAGE+1)*PAGE;i++){
            Channel c=items.get(i);
            float x=484+i%COLS*250,y=156+i%PAGE/COLS*116;
            boolean on=i==index&&!tabFocus;
            rect(x,y,238,103,15,on?MINT:0xff172532);
            if(on)outline(x-4,y-4,246,111,19,1.35f,0x9e7af4d3);
            else outline(x,y,238,103,15,1,0x16ecfaff);
            label(c.name,x+21,y+34,26,on?DARK:WHITE,STRONG);
            label(c.detail,x+22,y+73,19,on?0xff24534f:LIGHT,Typeface.DEFAULT);
            if(home.favorites.contains(c))star(x+207,y+31,11,on?0xff13483f:0xffffd487,true);
        }
        line(56,639,1224,639,1,0xff243545);
        key("方向键",tabFocus?"切换分组":"选择频道",56,677);
        key("确定",tabFocus?"进入分组":"播放",308,677);
        key("长按确定",ch!=null&&home.favorites.contains(ch)?"取消收藏":"收藏",522,677);
        key("返回",tabFocus?"退出":"切换分组",790,677);
        if(!tabFocus && (index/PAGE+1)*PAGE<items.size())right("向下翻页  ↓",1224,677,18,MINT,HEAVY);
    }
    private void poster(Channel c) {
        layer.save();layer.translate(56,114);
        Path cut=new Path();cut.addRoundRect(new RectF(0,0,394,493),22,22,Path.Direction.CW);layer.clipPath(cut);
        int g=c==null?0:c.group;
        int[] top={0xff0d3657,0xff322551,0xff103856};
        int[] sky={0xff2c99a7,0xffa56786,0xff5b79ac};
        int[] sun={0xfffdeac1,0xffffdaad,0xffd2eafa};
        gradient(0,0,394,493,0,new LinearGradient(70,0,100,280,new int[]{top[g],sky[g],sun[g]},new float[]{0,.64f,1},Shader.TileMode.CLAMP));
        Random r=new Random(89);
        for(int i=0;i<76;i++)dot(r.nextInt(394),r.nextInt(165),r.nextFloat()*1.05f+.28f,0x88ffffff);
        gradient(0,0,394,295,0,new RadialGradient(263,161,145,0x99fff2bd,0x00ffe6b1,Shader.TileMode.CLAMP));
        dot(263,161,51,sun[g]);
        for(int i=0;i<3;i++) {
            Path m=new Path();m.moveTo(0,315);
            float rough=0;
            for(int x=0;x<=396;x+=3) {
                rough=rough*.82f+(r.nextFloat()-.5f)*7;
                float y=(float)(179+i*26+28*Math.sin(x*.017-2-i*.86)+13*Math.cos(x*.043+i)+8*Math.sin(x*.083+i)+rough);
                m.lineTo(x,y);
            }
            m.lineTo(396,315);m.close();pen(new int[]{0xff509096,0xff246071,0xff143f54}[i]);
            layer.drawPath(m,p);
        }
        gradient(0,261,394,232,0,new LinearGradient(0,261,0,465,new int[]{0xff64afa9,0xff1a5364,0xff0b2439,0xff081d32},null,Shader.TileMode.CLAMP));
        for(int i=0;i<90;i++){
            float x=261+(r.nextFloat()-.5f)*90,y=262+r.nextFloat()*65;
            line(x,y,x+r.nextInt(23),y,.4f+r.nextFloat(),0x65ffe6a9);
        }
        for(int j=0;j<2;j++) {
            Path ridge=new Path();ridge.moveTo(0,490);
            for(int i=0;i<=395;i+=5) {
                float y=196+j*36+(float)Math.pow(i/395f,.73)*199+7*(float)Math.sin(i*.032f+j)+r.nextFloat()*6;
                ridge.lineTo(i,y);
                if(i<145 && j==0) {
                    float size=10+r.nextFloat()*39;
                    ridge.lineTo(i+3,y-size);ridge.lineTo(i+8,y+5);
                }
            }
            ridge.lineTo(395,493);ridge.close();pen(j==0?0xff0e3245:0xff0c2739);layer.drawPath(ridge,p);
        }
        gradient(0,267,394,226,0,new LinearGradient(0,267,0,450,0x00091a2b,0xff091e31,Shader.TileMode.CLAMP));
        String source=c==null?"映台电视":"央视频";
        rect(25,25,119,38,19,0x59102234);dot(46,44,4.5f,MINT);label(source,61,44,18,WHITE,HEAVY);
        if(c!=null){
            if(home.favorites.contains(c))star(347,45,15,0xffffda87,true);
            label(c.name,29,336,c.name.length()>6?45:51,WHITE,STRONG);
            label(c.group==1?c.detail+"  ·  地方卫视":c.detail,31,390,25,0xffc6dceb,HEAVY);
            line(32,425,362,425,1,0x466e96b2);
            label(tabFocus ? "按下键选择频道" : "按确定键观看",32,457,19,MINT,HEAVY);
            line(338,457,360,457,2,MINT);line(353,450,360,457,2,MINT);line(353,464,360,457,2,MINT);
        } else label("映台",31,390,48,WHITE,STRONG);
        layer.restore();
    }
}
