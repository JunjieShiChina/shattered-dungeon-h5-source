// SPDX-License-Identifier: GPL-3.0-or-later
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;

/** First-floor presentation layers. Tile and visibility state are read from the existing level. */
final class FloorOneVisuals {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final String VIGNETTE_TEXTURE = "floor-one/vignette";

	private FloorOneVisuals() {
	}

	/** Grounded contact shadow drawn before the actor sprites. */
	static final class ContactShadow extends Gizmo {

		private final Halo shadow = new Halo(10, 0x080c14, 0.75f);

		@Override
		public void draw() {
			Visual hero = Dungeon.hero.sprite;
			if (hero != null && hero.visible) {
				shadow.camera = Camera.main;
				shadow.radius(10);
				shadow.scale.y *= 0.40f;
				shadow.point(hero.x + hero.width() * 0.58f, hero.y + hero.height() - 2).draw();
			}
		}

		@Override
		public void destroy() {
			shadow.destroy();
			super.destroy();
		}
	}

	/** Cool ambient grade, amber pools of light and moving motes, all masked by the original fog. */
	static final class Lighting extends Gizmo {

		private final Level level;
		private final Visual hero;
		private final ColorBlock ambient = new ColorBlock(1, 1, 0xffc8d9ee);
		private final Halo light = new Halo(30, 0xffc177, 0.5f);
		private final ColorBlock ember = new ColorBlock(1, 1, 0xffffd295);
		private final ColorBlock sconce = new ColorBlock(1, 1, 0xffd88d54);
		private float time;

		Lighting(Level level, Visual hero) {
			this.level = level;
			this.hero = hero;
		}

		@Override
		public void update() {
			time += Game.elapsed;
		}

		@Override
		public void draw() {
			Camera view = Camera.main;
			ambient.camera = light.camera = ember.camera = sconce.camera = view;
			ambient.x = view.scroll.x - 16;
			ambient.y = view.scroll.y - 16;
			ambient.size(view.width + 32, view.height + 32);
			Gdx.gl.glBlendFunc(GL20.GL_ZERO, GL20.GL_SRC_COLOR);
			ambient.draw();

			Blending.setLightMode();
			float heroX = hero.x + hero.width() * 0.5f;
			float heroY = hero.y + hero.height() * 0.7f;
			if (hero.visible) {
				glow(heroX, heroY, 59, 0.83f, 0xffbb77, 0.29f + 0.023f * wave(time * 2.6f));
				glow(heroX, heroY, 25, 0.77f, 0xffd2a0, 0.11f);
			}

			int width = level.width();
			int minX = Math.max(0, (int) Math.floor((view.scroll.x - 50) / TILE));
			int minY = Math.max(0, (int) Math.floor((view.scroll.y - 50) / TILE));
			int maxX = Math.min(width, (int) Math.ceil((view.scroll.x + view.width + 50) / TILE));
			int maxY = Math.min(level.height() - 1, (int) Math.ceil((view.scroll.y + view.height + 50) / TILE));
			for (int y = minY; y < maxY; y++) {
				for (int x = minX; x < maxX; x++) {
					int cell = x + y * width;
					int variety = pattern(x, y);
					if ((variety & 7) == 2 && isWallFace(level, cell) && level.heroFOV[cell + width]) {
						drawSconce(x * TILE + 8, y * TILE + 13, variety);
					} else if ((variety & 3) == 1 && level.map[cell] == Terrain.WATER && level.heroFOV[cell]) {
						float phase = time * 1.4f + (variety & 31);
						glow(x * TILE + 8 + wave(phase) * 3, y * TILE + 8, 13, 0.45f,
								0x55c5cb, 0.19f + 0.06f * wave(phase));
					}
				}
			}
			Blending.setNormalMode();
		}

		private void drawSconce(float x, float y, int variety) {
			float flicker = 0.44f + 0.055f * wave(time * 6.0f + (variety & 31));
			glow(x, y + 8, 40, 0.92f, 0xffad57, flicker);
			glow(x, y, 12, 0.92f, 0xffd697, 0.45f);
			sconce.x = x - 1.0f;
			sconce.y = y - 2.0f;
			sconce.size(2.0f, 4.0f);
			sconce.alpha(0.9f);
			sconce.draw();
			for (int index = 0; index < 4; index++) {
				float cycle = time * (0.28f + index * 0.035f) + index * 0.24f + (variety & 15) * 0.047f;
				float rise = cycle - (float) Math.floor(cycle);
				ember.x = x + wave(time * 1.8f + index * 7.0f + (variety & 15)) * (1 + rise * 6);
				ember.y = y - 1 - rise * 13;
				ember.size(0.65f, 0.65f);
				ember.alpha(wave(rise * (float) Math.PI) * 0.58f);
				ember.draw();
			}
		}

		private void glow(float x, float y, float radius, float compression, int tint, float strength) {
			light.radius(radius);
			light.scale.y *= compression;
			light.hardlight(tint);
			light.alpha(strength);
			light.point(x, y).draw();
		}

		@Override
		public void destroy() {
			ambient.destroy();
			light.destroy();
			sconce.destroy();
			ember.destroy();
			super.destroy();
		}
	}

	/** A fixed-camera falloff drawn below the HUD and all input overlays. */
	static final class Vignette extends Gizmo {

		private final Image falloff = new Image(vignetteTexture());

		@Override
		public void draw() {
			Camera view = Camera.main;
			falloff.camera = view;
			falloff.x = view.scroll.x - 12;
			falloff.y = view.scroll.y - 12;
			falloff.scale.set((view.width + 24f) / 128f, (view.height + 24f) / 128f);
			falloff.draw();
		}

		@Override
		public void destroy() {
			falloff.destroy();
			super.destroy();
		}
	}

	private static boolean isWallFace(Level level, int cell) {
		return DungeonTileSheet.wallStitcheable(level.map[cell])
				&& !DungeonTileSheet.wallStitcheable(level.map[cell + level.width()])
				&& level.map[cell + level.width()] != Terrain.CHASM;
	}

	private static float wave(float phase) {
		return (float) Math.sin(phase);
	}

	private static int pattern(int x, int y) {
		int mixed = x * 0x1f123bb5 ^ y * 0x5f356495;
		return mixed ^ (mixed >>> 13);
	}

	private static String vignetteTexture() {
		if (!TextureCache.contains(VIGNETTE_TEXTURE)) {
			Pixmap pixels = TextureCache.create(VIGNETTE_TEXTURE, 128, 128).bitmap;
			for (int y = 0; y < 128; y++) {
				for (int x = 0; x < 128; x++) {
					float u = (x - 63.5f) / 63.5f;
					float v = (y - 63.5f) / 63.5f;
					float edge = Math.max(0, Math.min(1, (u * u + v * v - 0.27f) * 0.72f));
					pixels.drawPixel(x, y, 0x05091200 | (int) (edge * edge * 134));
				}
			}
		}
		return VIGNETTE_TEXTURE;
	}
}
