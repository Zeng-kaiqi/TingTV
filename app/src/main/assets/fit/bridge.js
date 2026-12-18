(function () {
    let wide = true;
    async function tick() {
        try {
            const state = fitTingTV(wide);
            wide = await browser.runtime.sendNativeMessage("tingtv", state) !== "page";
        } catch (e) {}
        setTimeout(tick, 900);
    }
    tick();
})();
