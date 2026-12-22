(function () {
    "use strict";

    const adUnitId = document.currentScript.dataset.adUnitId;
    const spd = window.spd = window.spd || {};
    let video;
    let pending;
    let awaitingClose = false;

    function available() {
        return Boolean(adUnitId && !awaitingClose && window.tap &&
            typeof window.tap.createRewardedVideoAd === "function");
    }

    function finish(request, result) {
        if (pending !== request) return;
        pending = null;
        clearTimeout(request.timer);
        request.done(result);
    }

    function getVideo() {
        if (video) return video;
        const instance = window.tap.createRewardedVideoAd({adUnitId});
        instance.onClose((result) => {
            awaitingClose = false;
            if (pending && pending.showAttempted) {
                finish(pending, result && result.isEnded === true ? "completed" : "closed");
            }
        });
        video = instance;
        return video;
    }

    function show(done) {
        if (!available() || pending) {
            done("unavailable");
            return;
        }
        const request = {done, showAttempted: false};
        pending = request;
        request.timer = setTimeout(() => {
            // A late platform callback must not be attributed to a different reward.
            awaitingClose = request.showAttempted;
            finish(request, "unavailable");
        }, 90000);

        function showIfCurrent() {
            if (pending !== request) return;
            request.showAttempted = true;
            return getVideo().show();
        }

        Promise.resolve().then(showIfCurrent).catch(() => {
            if (pending !== request) return;
            request.showAttempted = false;
            return getVideo().load().then(showIfCurrent);
        }).catch(() => finish(request, "unavailable"));
    }

    spd.rewardedAds = {available, show};
}());
