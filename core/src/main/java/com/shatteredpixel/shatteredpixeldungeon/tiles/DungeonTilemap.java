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

package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

public abstract class DungeonTilemap extends Tilemap {

	public static final int SIZE = 16;

	protected int[] map;

	public DungeonTilemap(String tex) {
		super(tex, new TextureFilm( tex, SIZE, SIZE ) );
	}

	@Override
	public void map(int[] data, int cols) {
		map = data;

		super.map(new int[data.length], cols);

		int rows = data.length / cols;

		width =
				(cols + rows - 1)
						* IsometricProjection.HALF_WIDTH
						+ IsometricProjection.TILE_WIDTH;

		height =
				(cols + rows - 1)
						* IsometricProjection.HALF_HEIGHT
						+ IsometricProjection.TILE_HEIGHT;
	}

	@Override
	public synchronized void updateMap() {
		for (int i = 0; i < data.length; i++)
			data[i] = getTileVisual(i ,map[i], false);
		super.updateMap();
	}

	@Override
	public synchronized void updateMapCell(int cell) {
		//update in a 3x3 grid to account for neighbours which might also be affected
		if (Dungeon.level.insideMap(cell)) {
			for (int i : PathFinder.NEIGHBOURS9) {
				data[cell + i] = getTileVisual(cell + i, map[cell + i], false);
			}
			super.updateMapCell(cell - mapWidth - 1);
			super.updateMapCell(cell + mapWidth + 1);

		//unless we're at the level's edge, then just do the one tile.
		} else {
			data[cell] = getTileVisual(cell, map[cell], false);
			super.updateMapCell(cell);
		}
	}

	protected abstract int getTileVisual(int pos, int tile, boolean flat);

	public int screenToTile(int x, int y ){
		return screenToTile(x, y, false);
	}

	public int screenToTile(int x, int y, boolean wallAssist) {

		PointF worldPoint = camera().screenToCamera(x, y);

		worldPoint.offset(this.point().negate());

		PointF gridPoint = IsometricProjection.worldToGrid(
				worldPoint.x,
				worldPoint.y,
				Dungeon.level.height()
		);

		int column = (int)Math.floor(gridPoint.x);
		int row = (int)Math.floor(gridPoint.y);

		column = Math.max(
				0,
				Math.min(column, Dungeon.level.width() - 1)
		);

		row = Math.max(
				0,
				Math.min(row, Dungeon.level.height() - 1)
		);

		int cell = column + row * Dungeon.level.width();

		return cell;
	}

	@Override
	protected void updateVerticesForCell(
			float[] vertices,
			int pos,
			float ignoredX1,
			float ignoredY1,
			float ignoredX2,
			float ignoredY2,
			RectF uv
	) {
		int column = pos % mapWidth;
		int row = pos / mapWidth;

		PointF world = IsometricProjection.gridToWorld(
				column,
				row,
				mapHeight
		);

		float left = world.x;
		float top = world.y;

		float centerX = left + IsometricProjection.HALF_WIDTH;
		float centerY = top + IsometricProjection.HALF_HEIGHT;

		float right = left + IsometricProjection.TILE_WIDTH;
		float bottom = top + IsometricProjection.TILE_HEIGHT;

		/*
		 * Ordre des quatre sommets :
		 *
		 *          0
		 *        /   \
		 *       3     1
		 *        \   /
		 *          2
		 */

		// Sommet supérieur
		vertices[0] = centerX;
		vertices[1] = top;
		vertices[2] = uv.left;
		vertices[3] = uv.top;

		// Sommet droit
		vertices[4] = right;
		vertices[5] = centerY;
		vertices[6] = uv.right;
		vertices[7] = uv.top;

		// Sommet inférieur
		vertices[8] = centerX;
		vertices[9] = bottom;
		vertices[10] = uv.right;
		vertices[11] = uv.bottom;

		// Sommet gauche
		vertices[12] = left;
		vertices[13] = centerY;
		vertices[14] = uv.left;
		vertices[15] = uv.bottom;
	}

	private boolean isWallAssistable(int cell){
		if (map == null || cell >= size){
			return false;
		}

		if (DungeonTileSheet.wallStitcheable(map[cell])){
			return true;
		}

		//caves region deco is very wall-like, so it counts
		if (Dungeon.depth >= 10 && Dungeon.depth <= 15
				&& (map[cell] == Terrain.REGION_DECO || map[cell] == Terrain.REGION_DECO_ALT)) {
			return true;
		}

		return false;
	}
	
	@Override
	public boolean overlapsPoint( float x, float y ) {
		return true;
	}
	
	public void discover( int pos, int oldValue ) {
		
		int visual = getTileVisual( pos, oldValue, false);
		if (visual < 0) return;
		
		final Image tile = new Image( texture );
		tile.frame( tileset.get( getTileVisual( pos, oldValue, false)));
		tile.point( tileToWorld( pos ) );

		parent.add( tile );
		
		parent.add( new AlphaTweener( tile, 0, 0.6f ) {
			protected void onComplete() {
				tile.killAndErase();
				killAndErase();
			}
		} );
	}

	public static PointF tileToWorld(int pos) {
		int column = pos % Dungeon.level.width();
		int row = pos / Dungeon.level.width();

		return IsometricProjection.gridToWorld(
				column,
				row,
				Dungeon.level.height()
		);
	}

	public static PointF tileCenterToWorld(int pos) {
		int column = pos % Dungeon.level.width();
		int row = pos / Dungeon.level.width();

		return IsometricProjection.gridToWorldCenter(
				column,
				row,
				Dungeon.level.height()
		);
	}

	public static PointF raisedTileCenterToWorld(int pos) {
		PointF center = tileCenterToWorld(pos);

		center.y -= IsometricProjection.HALF_HEIGHT * 0.8f;

		return center;
	}

	public static int worldToTile(float x, float y, int width) {
		if (Dungeon.level == null) {
			return 0;
		}

		PointF grid = IsometricProjection.worldToGrid(
				x,
				y,
				Dungeon.level.height()
		);

		int column = (int)Math.floor(grid.x);
		int row = (int)Math.floor(grid.y);

		column = Math.max(
				0,
				Math.min(column, Dungeon.level.width() - 1)
		);

		row = Math.max(
				0,
				Math.min(row, Dungeon.level.height() - 1)
		);

		return column + row * width;
	}

	@Override
	public boolean overlapsScreenPoint( int x, int y ) {
		return true;
	}

}
