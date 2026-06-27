package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.watabou.utils.PointF;

/**
 * Conversion entre la grille logique carrée du jeu et le rendu isométrique.
 *
 * La logique du niveau continue à utiliser des coordonnées (column, row).
 * Seul le rendu utilise cette projection.
 */
public final class IsometricProjection {

    /**
     * Largeur affichée d'une tuile.
     *
     * Les textures originales font 16x16 pixels.
     */
    public static final float TILE_WIDTH = DungeonTilemap.SIZE;

    /**
     * Hauteur du losange.
     *
     * 8 pixels donne un ratio isométrique 2:1 :
     * 16 pixels de large pour 8 pixels de haut.
     */
    public static final float TILE_HEIGHT = DungeonTilemap.SIZE / 2f;

    public static final float HALF_WIDTH = TILE_WIDTH / 2f;
    public static final float HALF_HEIGHT = TILE_HEIGHT / 2f;

    private IsometricProjection() {
        // Utility class
    }

    /**
     * Coordonnée écran du sommet gauche de la zone contenant la tuile.
     *
     * originX permet d'éviter que les lignes situées à gauche aient
     * des coordonnées négatives.
     */
    public static PointF gridToWorld(
            int column,
            int row,
            int levelHeight
    ) {
        float originX = (levelHeight - 1) * HALF_WIDTH;

        float x = originX + (column - row) * HALF_WIDTH;
        float y = (column + row) * HALF_HEIGHT;

        return new PointF(x, y);
    }

    /**
     * Centre visuel du losange.
     */
    public static PointF gridToWorldCenter(
            int column,
            int row,
            int levelHeight
    ) {
        PointF topLeft = gridToWorld(column, row, levelHeight);

        return new PointF(
                topLeft.x + HALF_WIDTH,
                topLeft.y + HALF_HEIGHT
        );
    }

    /**
     * Conversion inverse utilisée pour les clics.
     */
    public static PointF worldToGrid(
            float worldX,
            float worldY,
            int levelHeight
    ) {
        float originX = (levelHeight - 1) * HALF_WIDTH;

        float localX = worldX - originX;

        float column =
                localX / TILE_WIDTH
                        + worldY / TILE_HEIGHT;

        float row =
                worldY / TILE_HEIGHT
                        - localX / TILE_WIDTH;

        return new PointF(column, row);
    }
}