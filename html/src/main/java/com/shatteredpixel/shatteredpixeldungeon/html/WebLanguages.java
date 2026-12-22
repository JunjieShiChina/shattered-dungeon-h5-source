package com.shatteredpixel.shatteredpixeldungeon.html;

import com.badlogic.gdx.Gdx;
import com.github.xpenatan.gdx.teavm.backends.web.WebFiles;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetInstance;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoaderListener;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetType;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.WebBlob;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

final class WebLanguages {

	private static final HashSet<String> loaded = new HashSet<>();

	static void load(String code, Consumer<Boolean> complete) {
		if (loaded.contains(code)) {
			complete.accept(true);
			return;
		}
		String url = new WebBaseUrl().getBaseUrl() + "assets/locales/" + code + ".pack.gz";
		AssetInstance.getDownloaderInstance().load(true, url, AssetType.Binary, new AssetLoaderListener<WebBlob>() {
			@Override
			public void onSuccess(String url, WebBlob archive) {
				try (DataInputStream input = new DataInputStream(new BufferedInputStream(new GZIPInputStream(archive.read())))) {
					WebFiles files = (WebFiles) Gdx.files;
					int count = input.readInt();
					for (int i = 0; i < count; i++) {
						String path = input.readUTF();
						byte[] bytes = new byte[input.readInt()];
						input.readFully(bytes);
						files.internalStorage.putFileInternal("/" + path + "/", bytes);
					}
				} catch (IOException | RuntimeException error) {
					complete.accept(false);
					return;
				}
				loaded.add(code);
				complete.accept(true);
			}

			@Override
			public void onFailure(String url) {
				complete.accept(false);
			}
		});
	}
}
