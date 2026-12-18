// Only change the layout of the official player. All video, controls,
// subscriptions and availability notices are provided by the website.
function fitTingTV(wide) {
    var ysp = location.hostname === "www.yangshipin.cn";
    var box = document.querySelector(ysp ? ".tv-main-con-l-vid .c-container" : "#player");
    var video = (box || document).querySelector("video");
    if (!box && video) box = video.parentElement.parentElement;
    var style = document.getElementById("tingtv-size");
    if (box && wide) {
        if (!style) {
            style = document.createElement('style');
            style.id = "tingtv-size";
            style.textContent =
                'html,body{overflow:hidden!important;background:#000!important}' +
                '[data-tingtv]{position:fixed!important;inset:0!important;left:0!important;top:0!important;' +
                'margin:0!important;padding:0!important;width:100vw!important;height:100vh!important;' +
                'max-height:none!important;max-width:none!important;z-index:9999!important;background:black!important}' +
                '[data-tingtv] .video-con,[data-tingtv] video{width:100%!important;height:100%!important;object-fit:contain!important}';
            document.documentElement.appendChild(style);
        }
        if (!box.hasAttribute('data-tingtv')) box.setAttribute('data-tingtv','1');
    } else if (style) style.remove();
    if (!video) return "loading";
    if (video.error) return "error";
    if (video.readyState >= 2 && video.videoWidth > 0) {
        if (!video.paused && !video.hasAttribute('data-tingtv-sound')) {
            video.setAttribute('data-tingtv-sound','1');
            video.muted = false;
        }
        return video.paused ? "paused" : "playing";
    }
    return "loading";
}
