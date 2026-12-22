/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.html;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Small bridge to the browser and to the helpers defined in webapp/index.html (window.spd).
 * Every helper on the page side is optional, so the game still runs if the page is replaced.
 */
public class WebJS {

	@JSFunctor
	public interface Callback extends JSObject {
		void call();
	}

	@JSFunctor
	public interface StateProvider extends JSObject {
		String state();
	}

	@JSFunctor
	public interface RewardCallback extends JSObject {
		void done(String result);
	}

	@JSFunctor
	public interface PointerInput extends JSObject {
		void accept(int phase, int x, int y, int pointer, int button);
	}

	@JSBody(params = "input", script = "if (window.spd && window.spd.installAndroidInput) window.spd.installAndroidInput(input);")
	public static native void installAndroidInput(PointerInput input);

	@JSBody(script = "return !!(window.spd && window.spd.rewardedAds && window.spd.rewardedAds.available());")
	public static native boolean rewardedAdsAvailable();

	@JSBody(params = "callback", script = "if (window.spd && window.spd.rewardedAds) window.spd.rewardedAds.show(callback);"
			+ " else callback('unavailable');")
	public static native void showRewardedAd(RewardCallback callback);

	@JSBody(params = "p", script = "window.spd = window.spd || {}; window.spd.state = p;")
	public static native void registerState(StateProvider p);

	@JSFunctor
	public interface Toggle extends JSObject {
		void set(boolean on);
	}

	//test tooling, see AutoTest
	@JSBody(params = { "toggle", "status" }, script = "window.spd = window.spd || {};"
			+ " window.spd.autotest = toggle; window.spd.autotestStatus = status;")
	public static native void registerAutoTest(Toggle toggle, StateProvider status);

	@JSBody(params = "cb", script = "window.spd = window.spd || {}; window.spd.onFullscreenExit = cb;")
	public static native void onFullscreenExit(Callback cb);

	@JSBody(script = "return /iPad|iPhone|iPod/.test(navigator.userAgent)"
			+ " || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);")
	public static native boolean isIOS();

	@JSBody(script = "return navigator.language || (navigator.languages && navigator.languages[0]) || 'en';")
	public static native String browserLanguage();

	@JSBody(script = "return /Android/i.test(navigator.userAgent);")
	public static native boolean isAndroid();

	@JSBody(script = "return !!(window.spd && window.spd.isAndroidTapTapHost && window.spd.isAndroidTapTapHost());")
	public static native boolean isAndroidTapTapHost();

	@JSBody(script = "return typeof matchMedia === 'function' && matchMedia('(any-pointer: coarse)').matches;")
	public static native boolean hasCoarsePointer();

	@JSBody(script = "return /Mac/i.test(navigator.platform || navigator.userAgent);")
	public static native boolean isMac();

	@JSBody(script = "return /Win/i.test(navigator.platform || navigator.userAgent);")
	public static native boolean isWindows();

	//major iOS version, 0 if unknown / not iOS
	@JSBody(script = "var m = navigator.userAgent.match(/OS (\\d+)_/) || navigator.userAgent.match(/Version\\/(\\d+)/);"
			+ "return m ? parseInt(m[1]) : 0;")
	public static native int iOSVersion();

	@JSBody(script = "try { var a = document.createElement('audio');"
			+ " return !!a.canPlayType && a.canPlayType('audio/ogg; codecs=\"vorbis\"') !== ''; }"
			+ " catch (e) { return false; }")
	public static native boolean canPlayOgg();

	// Some Android hosts stall on the first Web Audio resume. Howler can use HTML5 audio instead.
	@JSBody(script = "if (window.spd && window.spd.isAndroidTapTapHost() && window.Howler) {"
			+ " window.Howler.autoUnlock = false; window.Howler.usingWebAudio = false; }")
	public static native void configureAudio();

	@JSBody(script = "return !!(navigator.vibrate);")
	public static native boolean canVibrate();

	@JSBody(params = "ms", script = "try { navigator.vibrate(ms); } catch (e) {}")
	public static native void vibrate(int ms);

	@JSBody(script = "var d = document.documentElement;"
			+ " if (window.spd && window.spd.isAndroidTapTapHost && window.spd.isAndroidTapTapHost()) return false;"
			+ " return !!(d.requestFullscreen || d.webkitRequestFullscreen);")
	public static native boolean fullscreenSupported();

	@JSBody(params = "on", script = "if (window.spd && window.spd.setFullscreen) window.spd.setFullscreen(on);")
	public static native void setFullscreen(boolean on);

	@JSBody(params = "landscape", script = "if (window.spd && window.spd.setLandscape) window.spd.setLandscape(landscape);")
	public static native void setLandscape(boolean landscape);

	@JSBody(params = "url", script = "var w = window.open(url, '_blank', 'noopener'); return !!w;")
	public static native boolean openURL(String url);

	@JSBody(script = "return !!(window.spd && window.spd.showOpenSource && window.spd.showOpenSource());")
	public static native boolean showOpenSource();

	//safe area insets in CSS pixels, [left, top, right, bottom]
	@JSBody(script = "return (window.spd && window.spd.safeInsets) ? window.spd.safeInsets() : [0,0,0,0];")
	public static native double[] safeInsets();

	@JSBody(script = "var canvas = document.getElementById('canvas');"
			+ " return canvas && canvas.clientWidth > 0 ? canvas.width / canvas.clientWidth : 1;")
	public static native double canvasPixelRatio();

	@JSBody(params = { "done", "total" }, script = "if (window.spd && window.spd.progress) window.spd.progress(done, total);")
	public static native void loadProgress(int done, int total);

	@JSBody(script = "if (window.spd && window.spd.loaded) window.spd.loaded();")
	public static native void loaded();

	@JSBody(params = "message", script = "console.error(message); if (window.spd && window.spd.crash) window.spd.crash(message);")
	public static native void crash(String message);

	@JSBody(script = "if (window.spd && window.spd.exit) window.spd.exit();")
	public static native void exit();

	@JSBody(params = "dump", script = "window.spd = window.spd || {}; window.spd.seedCheckResult = dump;"
			+ " console.log(dump); if (window.spd.loaded) window.spd.loaded();"
			+ " var pre = document.createElement('pre'); pre.id = 'seedcheck'; pre.textContent = dump;"
			+ " pre.style.cssText = 'position:fixed;inset:0;margin:0;overflow:auto;background:#000;color:#ddd;font-size:11px;z-index:20;user-select:text;-webkit-user-select:text';"
			+ " document.body.appendChild(pre);"
			+ " var a = document.createElement('a'); a.textContent = 'Download'; a.download = 'seedcheck-web.txt';"
			+ " a.href = URL.createObjectURL(new Blob([dump], {type: 'text/plain'}));"
			+ " a.style.cssText = 'position:fixed;top:8px;right:8px;z-index:21;padding:6px 12px;background:#ffcc33;color:#000;font:14px monospace';"
			+ " document.body.appendChild(a);")
	public static native void seedCheckResult(String dump);

	@JSBody(params = "key", script = "try { return new URLSearchParams(location.search).get(key); } catch (e) { return null; }")
	public static native String queryParam(String key);

}
