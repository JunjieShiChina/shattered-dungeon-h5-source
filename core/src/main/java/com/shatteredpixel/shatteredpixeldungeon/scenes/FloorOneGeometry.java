// SPDX-License-Identifier: GPL-3.0-or-later
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.FloatArray;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.FogOfWar;
import com.watabou.glwrap.Attribute;
import com.watabou.glwrap.Blending;
import com.watabou.glwrap.Program;
import com.watabou.glwrap.Shader;
import com.watabou.glwrap.Texture;
import com.watabou.glwrap.Uniform;
import com.watabou.glwrap.Vertexbuffer;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;

import java.nio.FloatBuffer;

/** Oblique 3D masonry projected onto the unchanged 2D floor grid. */
final class FloorOneGeometry extends Gizmo {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final int STRIDE = 7;
	private static final byte PAVING = 1;
	private static final byte WALL = 2;
	private static final byte ARCH = 3;
	private static final byte VISIBLE_CAP = 4;

	private final Level level;
	private final byte[] materials;
	private final FloatArray triangles = new FloatArray();
	private FloatBuffer data;
	private Vertexbuffer mesh;
	private MasonryProgram program;
	private int vertexCount;

	FloorOneGeometry(Level level) {
		this.level = level;
		materials = new byte[level.map.length];
	}

	static boolean isWall(int tile) {
		return tile == Terrain.WALL || tile == Terrain.WALL_DECO || tile == Terrain.SECRET_DOOR;
	}

	@Override
	public void draw() {
		updateMesh();
		drawMesh(null);
	}

	Gizmo raisedSilhouettes(FogOfWar fog) {
		return new Gizmo() {
			@Override
			public void draw() {
				drawMesh(fog);
			}
		};
	}

	private void drawMesh(FogOfWar fog) {
		if (vertexCount == 0) {
			return;
		}
		if (program == null) {
			program = new MasonryProgram();
		}
		Camera view = Camera.main;
		NoosaScript noosa = NoosaScript.get();
		noosa.camera(view);
		GL20 gl = Gdx.gl20;
		gl.glDepthMask(true);
		gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
		gl.glEnable(GL20.GL_DEPTH_TEST);
		gl.glDepthFunc(GL20.GL_LEQUAL);
		if (fog == null) Blending.disable();
		else Blending.useDefault();
		try {
			program.use();
			program.camera.valueM4(view.matrix);
			program.depthOrigin.value1f(view.scroll.y + view.height * 0.5f);
			program.drawCap.value1f(fog == null ? 0f : 1f);
			if (fog != null) {
				Texture.activate(0);
				fog.texture.bind();
				program.fogScale.value2f(1f / fog.width(), 1f / fog.height());
			}
			Visual hero = Dungeon.hero.sprite;
			if (hero != null) {
				program.lantern.value2f(hero.x + hero.width() * 0.5f, hero.y + hero.height() * 0.7f);
			}
			mesh.updateGLData();
			mesh.bind();
			program.position.enable();
			program.surface.enable();
			program.position.vertexBuffer(3, STRIDE, 0);
			program.surface.vertexBuffer(4, STRIDE, 3);
			gl.glDrawArrays(GL20.GL_TRIANGLES, 0, vertexCount);
		} finally {
			program.position.disable();
			program.surface.disable();
			mesh.release();
			gl.glDepthFunc(GL20.GL_LESS);
			gl.glDisable(GL20.GL_DEPTH_TEST);
			Blending.useDefault();
			noosa.use();
		}
	}

	private void updateMesh() {
		boolean changed = false;
		for (int cell = 0; cell < materials.length; cell++) {
			byte material = materialFor(cell);
			if (materials[cell] != material) {
				materials[cell] = material;
				changed = true;
			}
		}
		if (!changed) {
			return;
		}
		triangles.clear();
		for (int cell = 0; cell < materials.length; cell++) {
			if (materials[cell] == PAVING) {
				float x = (cell % level.width()) * TILE;
				float y = (cell / level.width()) * TILE;
				top(x, y, x + TILE, y + TILE, 0, 0, 1f);
			}
		}
		for (int cell = 0; cell < materials.length; cell++) {
			float x = (cell % level.width()) * TILE;
			float y = (cell / level.width()) * TILE;
			int cap = materials[cell] & VISIBLE_CAP;
			if ((materials[cell] & ~VISIBLE_CAP) == WALL) {
				wall(x, y, wallCorners(cell), cap);
			} else if ((materials[cell] & ~VISIBLE_CAP) == ARCH) {
				arch(x, y, cap);
			}
		}
		vertexCount = triangles.size / STRIDE;
		if (vertexCount == 0) {
			return;
		}
		if (data == null || data.capacity() < triangles.size) {
			data = BufferUtils.newFloatBuffer(triangles.size);
		}
		data.clear();
		data.put(triangles.items, 0, triangles.size).flip();
		if (mesh == null) {
			mesh = new Vertexbuffer(data);
		} else {
			mesh.updateVertices(data);
		}
	}

	private byte materialFor(int cell) {
		int tile = level.map[cell];
		if (isWall(tile)) {
			if (level.heroFOV[cell] || bordersFloor(cell, true)) {
				return WALL | VISIBLE_CAP;
			}
			return seen(cell) || bordersFloor(cell, false) ? WALL : 0;
		}
		if (!seen(cell)) {
			return 0;
		}
		switch (tile) {
			case Terrain.EMPTY:
			case Terrain.EMPTY_DECO:
			case Terrain.EMPTY_SP:
			case Terrain.SECRET_TRAP:
			case Terrain.TRAP:
			case Terrain.INACTIVE_TRAP:
				return PAVING;
			case Terrain.DOOR:
			case Terrain.OPEN_DOOR:
			case Terrain.LOCKED_DOOR:
				int width = level.width();
				return cell % width > 0 && cell % width < width - 1
						&& isWall(level.map[cell - 1]) && isWall(level.map[cell + 1])
						? (byte) (ARCH | (level.heroFOV[cell] ? VISIBLE_CAP : 0)) : 0;
			default:
				return 0;
		}
	}

	private boolean bordersFloor(int cell, boolean currentlyVisible) {
		int width = level.width();
		return (cell >= width && knownFloor(cell - width, currentlyVisible))
				|| (cell + width < level.map.length && knownFloor(cell + width, currentlyVisible))
				|| (cell % width > 0 && knownFloor(cell - 1, currentlyVisible))
				|| (cell % width < width - 1 && knownFloor(cell + 1, currentlyVisible));
	}

	private boolean knownFloor(int cell, boolean currentlyVisible) {
		return !isWall(level.map[cell]) && (currentlyVisible ? level.heroFOV[cell] : seen(cell));
	}

	private boolean seen(int cell) {
		return level.heroFOV[cell] || level.visited[cell] || level.mapped[cell];
	}

	private boolean wallCorners(int cell) {
		int width = level.width();
		boolean openX = (cell % width > 0 && !isWall(level.map[cell - 1]))
				|| (cell % width < width - 1 && !isWall(level.map[cell + 1]));
		boolean openY = (cell >= width && !isWall(level.map[cell - width]))
				|| (cell + width < level.map.length && !isWall(level.map[cell + width]));
		return openX && openY;
	}

	private void wall(float x, float y, boolean corner, int cap) {
		box(x, y, x + 16, y + 16, 0, 15, cap + 1);
		box(x + 0.55f, y + 0.55f, x + 15.45f, y + 15.45f, 15, 17, cap + 2);
		if (corner) {
			box(x + 3, y + 3, x + 13, y + 13, 17, 22, cap + 1);
			box(x + 2, y + 2, x + 14, y + 14, 22, 24, cap + 2);
		}
	}

	private void arch(float x, float y, int cap) {
		box(x, y + 6, x + 3, y + 12, 0, 13, cap + 1);
		box(x + 13, y + 6, x + 16, y + 12, 0, 13, cap + 1);
		box(x, y + 6, x + 5, y + 12, 13, 18, cap + 2);
		box(x + 11, y + 6, x + 16, y + 12, 13, 18, cap + 2);
		box(x + 4, y + 6, x + 12, y + 12, 17, 21, cap + 2);
	}

	private void box(float x, float y, float right, float bottom, float base, float height, float material) {
		top(x, y, right, bottom, height, material, 1.03f);
		face(x, y, right, y, base, height, x, right, material, 0.59f);
		face(right, y, right, bottom, base, height, y, bottom, material, 0.72f);
		face(x, bottom, right, bottom, base, height, x, right, material, 0.91f);
		face(x, y, x, bottom, base, height, y, bottom, material, 0.66f);
	}

	private void top(float x, float y, float right, float bottom, float z, float material, float shade) {
		vertex(x, y, z, x, y, material, shade);
		vertex(right, y, z, right, y, material, shade);
		vertex(right, bottom, z, right, bottom, material, shade);
		vertex(x, y, z, x, y, material, shade);
		vertex(right, bottom, z, right, bottom, material, shade);
		vertex(x, bottom, z, x, bottom, material, shade);
	}

	private void face(float x, float y, float endX, float endY, float base, float height,
					  float u, float endU, float material, float shade) {
		vertex(x, y, base, u, base, material, shade);
		vertex(endX, endY, base, endU, base, material, shade);
		vertex(endX, endY, height, endU, height, material, shade);
		vertex(x, y, base, u, base, material, shade);
		vertex(endX, endY, height, endU, height, material, shade);
		vertex(x, y, height, u, height, material, shade);
	}

	private void vertex(float x, float y, float z, float u, float v, float material, float shade) {
		triangles.add(x, y, z);
		triangles.add(u, v, material, shade);
	}

	@Override
	public void destroy() {
		if (mesh != null) mesh.delete();
		if (program != null) program.delete();
		super.destroy();
	}

	private static final class MasonryProgram extends Program {

		private final Attribute position;
		private final Attribute surface;
		private final Uniform camera;
		private final Uniform lantern;
		private final Uniform depthOrigin;
		private final Uniform drawCap;
		private final Uniform fogScale;

		MasonryProgram() {
			Shader vertex = Shader.createCompiled(Shader.VERTEX, VERTEX_SOURCE);
			Shader fragment = Shader.createCompiled(Shader.FRAGMENT, FRAGMENT_SOURCE);
			attach(vertex);
			attach(fragment);
			link();
			vertex.delete();
			fragment.delete();
			position = attribute("aPosition");
			surface = attribute("aSurface");
			camera = uniform("uCamera");
			lantern = uniform("uLantern");
			depthOrigin = uniform("uDepthOrigin");
			drawCap = uniform("uDrawCap");
			fogScale = uniform("uFogScale");
		}
	}

	private static final String VERTEX_SOURCE =
			"attribute vec3 aPosition;\n" +
			"attribute vec4 aSurface;\n" +
			"uniform mat4 uCamera;\n" +
			"uniform float uDepthOrigin;\n" +
			"varying vec4 vSurface;\n" +
			"varying vec3 vPosition;\n" +
			"void main() {\n" +
			"  vec2 screen = aPosition.xy + aPosition.z * vec2(0.28, -0.82);\n" +
			"  gl_Position = uCamera * vec4(screen, 0.0, 1.0);\n" +
			"  gl_Position.z = clamp((uDepthOrigin - aPosition.y - 1.5 * aPosition.z) * 0.0025, -0.95, 0.95);\n" +
			"  vSurface = aSurface;\n" +
			"  vPosition = aPosition;\n" +
			"}\n";

	private static final String FRAGMENT_SOURCE =
			"#ifdef GL_ES\nprecision mediump float;\n#endif\n" +
			"varying vec4 vSurface;\n" +
			"varying vec3 vPosition;\n" +
			"uniform vec2 uLantern;\n" +
			"uniform sampler2D uFog;\n" +
			"uniform vec2 uFogScale;\n" +
			"uniform float uDrawCap;\n" +
			"float variation(vec2 cell) {\n" +
			"  return fract(dot(mod(cell, 23.0), vec2(0.3169, 0.7313)));\n" +
			"}\n" +
			"void main() {\n" +
			"  float material = mod(vSurface.z, 4.0);\n" +
			"  bool floorTile = material < 0.5;\n" +
			"  bool coping = material > 1.5;\n" +
			"  float opacity = 1.0;\n" +
			"  if (uDrawCap > 0.5) {\n" +
			"    if (vSurface.z < 3.5 || vPosition.z < 4.0) discard;\n" +
			"    vec2 screen = vPosition.xy + vPosition.z * vec2(0.28, -0.82);\n" +
			"    float mask = texture2D(uFog, screen * uFogScale).a;\n" +
			"    opacity = smoothstep(0.77, 0.99, mask);\n" +
			"    if (opacity < 0.01) discard;\n" +
			"  }\n" +
			"  vec2 size = floorTile ? vec2(16.0, 8.0) : vec2(8.0, 5.0);\n" +
			"  vec2 st = vSurface.xy / size;\n" +
			"  st.x += mod(floor(st.y), 2.0) * 0.5;\n" +
			"  vec2 cell = floor(st);\n" +
			"  vec2 p = fract(st);\n" +
			"  vec2 edge = min(p, 1.0 - p) * size;\n" +
			"  float seam = smoothstep(0.19, 0.69, min(edge.x, edge.y));\n" +
			"  float bevel = (1.0 - smoothstep(0.27, 1.05, min(p.x * size.x, (1.0-p.y) * size.y))) * seam;\n" +
			"  float grain = variation(floor(vSurface.xy * 1.48)) - 0.5;\n" +
			"  float stone = variation(cell);\n" +
			"  vec3 color = floorTile ? vec3(0.22, 0.30, 0.32) : vec3(0.31, 0.38, 0.43);\n" +
			"  if (coping) color = vec3(0.41, 0.46, 0.48);\n" +
			"  color += vec3(stone * 0.11 + grain * 0.039 + bevel * 0.107);\n" +
			"  color = mix(color * 0.39, color, seam) * vSurface.w;\n" +
			"  float lantern = 1.0 - smoothstep(10.0, 80.0, length(vPosition.xy - uLantern));\n" +
			"  color *= mix(vec3(0.61, 0.77, 0.86), vec3(1.12, 1.01, 0.91), lantern);\n" +
			"  color += vec3(0.085, 0.047, 0.017) * lantern * seam;\n" +
			"  if (uDrawCap > 0.5) color *= vec3(0.74, 0.82, 0.92);\n" +
			"  gl_FragColor = vec4(color, opacity);\n" +
			"}\n";
}
