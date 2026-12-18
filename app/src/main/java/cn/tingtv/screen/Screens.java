package cn.tingtv.screen;

import android.net.Uri;
import android.graphics.Bitmap;
import android.os.*;
import android.util.Log;
import android.view.View;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.mozilla.geckoview.*;

final class Screens {
    private static final String TAG="TingTV";
    static boolean official(String url) {
        if (url==null) return false;
        Uri u=Uri.parse(url);
        return "https".equals(u.getScheme()) && u.getPort()==-1 &&
                ("www.yangshipin.cn".equals(u.getHost()) || "tv.cctv.com".equals(u.getHost()));
    }
    private final Watch host;
    private final String url;
    private WebView web;
    private GeckoView view;
    private GeckoSession session;
    private static GeckoRuntime engine;
    private static GeckoResult<WebExtension> plugin;
    private String script;
    private boolean disposed;
    Screens(Watch w,String address) {host=w;url=address;}
    static boolean preferBundled() {
        if(Build.VERSION.SDK_INT<26)return true;
        try {
            String v=WebView.getCurrentWebViewPackage().versionName;
            return Integer.parseInt(v.split("\\.")[0])<95;
        } catch(Throwable e){return true;}
    }
    void open(boolean bundled) {
        try {
            if(bundled) gecko(); else system();
        } catch(Exception | LinkageError exc) {
            Log.e(TAG,"Browser unavailable",exc);
            host.failed("此内核无法启动，请切换内核");
        }
    }
    private void gecko() {
        if(engine==null){
            GeckoRuntimeSettings cfg = new GeckoRuntimeSettings.Builder()
                    .consoleOutput(false).build();
            engine=GeckoRuntime.create(host.home.getApplicationContext(),cfg);
            plugin=engine.getWebExtensionController()
                    .ensureBuiltIn("resource://android/assets/fit/","layout@tingtv.local");
        }
        view=new GeckoView(host.home);
        host.addView(view,0);
        GeckoSessionSettings options=new GeckoSessionSettings.Builder()
                .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP)
                .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_DESKTOP).build();
        session=new GeckoSession(options);
        session.setPermissionDelegate(new GeckoSession.PermissionDelegate(){
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,ContentPermission q){
                boolean playback=q.permission==PERMISSION_AUTOPLAY_AUDIBLE || q.permission==PERMISSION_AUTOPLAY_INAUDIBLE;
                return GeckoResult.fromValue(playback?ContentPermission.VALUE_ALLOW:ContentPermission.VALUE_DENY);
            }
        });
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s, LoadRequest r) {
                return GeckoResult.fromValue(official(r.uri)?AllowOrDeny.ALLOW:AllowOrDeny.DENY);
            }
            @Override public GeckoResult<String> onLoadError(GeckoSession s,String u,WebRequestError e) {
                if(!disposed)host.failed("官网暂时无法连接，请检查网络或重试");
                return null;
            }
        });
        session.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onCrash(GeckoSession s) {
                if(!disposed)host.failed("网页意外关闭，请切换内核或重试");
            }
        });
        session.open(engine);view.setSession(session);
        plugin.accept(ext->{
            if(disposed)return;
            session.getWebExtensionController().setMessageDelegate(ext,new WebExtension.MessageDelegate() {
                @Override public GeckoResult<Object> onMessage(String app,Object data,WebExtension.MessageSender sender) {
                    if(!disposed && data instanceof String)host.status((String)data);
                    return GeckoResult.fromValue((Object)(host.original?"page":"wide"));
                }
            },"tingtv");
            session.loadUri(url);
        },error->{
            if(disposed)return;
            Log.w(TAG,"Player layout unavailable",error);
            session.loadUri(url);
            host.notice("已使用官网原页");
        });
    }
    private final Runnable poll=new Runnable() {
        @Override public void run(){
            if(disposed||web==null)return;
            if(official(web.getUrl())) web.evaluateJavascript("(function(){"+script+"\nreturn fitTingTV("+!host.original+");})()",s->{
                if(!disposed && s!=null)host.status(s.replace("\"",""));
            });
            host.postDelayed(this,900);
        }
    };
    private void system() throws IOException {
        StringBuilder b=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(host.getResources().getAssets().open("fit/layout.js"), StandardCharsets.UTF_8))){
            for(String s;(s=r.readLine())!=null;) b.append(s).append('\n');
        }
        script=b.toString();
        web=new WebView(host.home);
        host.addView(web,0);
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        String ua=s.getUserAgentString().replaceFirst("\\([^)]*\\)","(X11; Linux x86_64)")
                .replace(" Mobile "," ").replace("Version/4.0 ","");
        s.setUserAgentString(ua);
        web.setBackgroundColor(0xff000000);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,String u){ return !official(u); }
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r) {
                return r.isForMainFrame() ? !official(r.getUrl().toString()) : !"https".equals(r.getUrl().getScheme());
            }
            @Override public void onPageStarted(WebView v,String u,Bitmap icon){
                if(!official(u)){v.stopLoading();return;}
                host.removeCallbacks(poll);host.postDelayed(poll,450);
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if(!disposed && req.isForMainFrame()) host.failed("官网暂时无法连接，请检查网络或重试");
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                if(!disposed){host.removeCallbacks(poll);host.removeView(v);web=null;v.destroy();host.failed("网页意外关闭，请切换内核或重试");}
                return true;
            }
        });
        web.loadUrl(url);
    }
    View content(){return web!=null?web:view;}
    void release(){
        disposed=true;
        host.removeCallbacks(poll);
        if(web!=null){host.removeView(web);web.stopLoading();web.destroy();web=null;}
        if(view!=null){host.removeView(view);view.releaseSession();view=null;}
        if(session!=null && session.isOpen())session.close();
    }
}
