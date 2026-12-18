package cn.tingtv.screen;

import android.graphics.*;
import android.view.View;
import android.os.SystemClock;
import java.util.*;

abstract class Ink extends View {
    final MainActivity home;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    static final int MINT=0xff7af4d3, WHITE=0xfff2f7ff, LIGHT=0xffa2b4c9, DARK=0xff092029, SKY=0xff192937;
    static final Typeface HEAVY=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static final Typeface STRONG=Typeface.create("sans-serif",Typeface.BOLD);
    Canvas layer;
    float scale, x0, y0;
    String toast="";
    final Runnable clearToast=()->{toast="";invalidate();};
    Ink(MainActivity a){super(a);home=a;setFocusable(true); if(android.os.Build.VERSION.SDK_INT>=26)setDefaultFocusHighlightEnabled(false);}
    @Override public final void onDraw(Canvas g){
        super.onDraw(g);layer=g;
        scale=Math.min(getWidth()/1280f,getHeight()/720f);
        x0=(getWidth()-1280*scale)/2; y0=(getHeight()-720*scale)/2;
        g.save();g.translate(x0,y0);g.scale(scale,scale);
        drawScreen();
        if(!toast.isEmpty()) {
            float w=measure(toast,22,HEAVY)+60;
            rect(640-w/2,555,w,60,30,0xf5f2fffc);
            mid(toast,640,585,22,DARK,HEAVY);
        }
        g.restore();layer=null;
    }
    abstract void drawScreen();
    void notice(String s){toast=s;removeCallbacks(clearToast);postDelayed(clearToast,1950);invalidate();}
    void pen(int color){
        p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);
    }
    void rect(float x,float y,float w,float h,float r,int color) {
        pen(color);layer.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    void outline(float x,float y,float w,float h,float r,float stroke,int color){
        pen(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);
        layer.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    void gradient(float x,float y,float w,float h,float radius,Shader s) {
        pen(WHITE);p.setShader(s);layer.drawRoundRect(x,y,x+w,y+h,radius,radius,p);p.setShader(null);
    }
    void dot(float x,float y,float r,int col){pen(col);layer.drawCircle(x,y,r,p);}
    void line(float x,float y,float a,float b,float width,int color) {
        pen(color);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width);layer.drawLine(x,y,a,b,p);
    }
    float measure(String s,float size,Typeface face) {p.setTextSize(size);p.setTypeface(face);return p.measureText(s);}
    void label(String s,float x,float y,float size,int color,Typeface face) {
        pen(color);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(size);p.setTypeface(face);
        layer.drawText(s,x,y-(p.ascent()+p.descent())/2,p);
    }
    void mid(String s,float x,float y,float size,int col,Typeface face) {
        label(s,x-measure(s,size,face)/2,y,size,col,face);
    }
    void right(String s,float x,float y,float size,int col,Typeface face){
        label(s,x-measure(s,size,face),y,size,col,face);
    }
    void star(float x,float y,float radius,int color,boolean filled) {
        Path path=new Path();
        for(int i=0;i<10;i++) {
            double a=i*Math.PI/5-Math.PI/2;
            float r=(i%2==0?radius:radius*.50f);
            float xx=x+(float)Math.cos(a)*r, yy=y+(float)Math.sin(a)*r;
            if(i==0) path.moveTo(xx,yy);else path.lineTo(xx,yy);
        }
        path.close();pen(color);
        if(!filled){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeJoin(Paint.Join.ROUND);}
        layer.drawPath(path,p);
    }
    void mark(float x,float y) {
        outline(x,y,45,33,10,3.6f,MINT);
        Path t=new Path();t.moveTo(x+18,y+9);t.lineTo(x+30,y+16.5f);t.lineTo(x+18,y+24);t.close();
        pen(MINT);layer.drawPath(t,p);line(x+16,y+40,x+29,y+40,3.5f,MINT);
    }
    String clock(){Calendar c=Calendar.getInstance();return String.format(Locale.US,"%02d:%02d",c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE));}
    void key(String key,String name,float left,float centerY) {
        float w=Math.max(measure(key,18,HEAVY)+24,44);
        outline(left,centerY-16,w,32,8,1.4f,0xff526477);
        mid(key,left+w/2,centerY,18,WHITE,HEAVY);
        label(name,left+w+11,centerY,18,LIGHT,Typeface.DEFAULT);
    }
}
