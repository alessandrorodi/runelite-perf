/*
 * Copyright (c) 2018-2021, Woox <https://github.com/wooxsolo>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.ui.overlay.outline;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.DecorativeObject;
import net.runelite.api.GameObject;
import net.runelite.api.GraphicsObject;
import net.runelite.api.GroundObject;
import net.runelite.api.ItemLayer;
import net.runelite.api.MainBufferProvider;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.TileItem;
import net.runelite.api.TileObject;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

@Singleton
public class ModelOutlineRenderer
{
	private static final int MAX_OUTLINE_WIDTH = 50;
	private static final int MAX_FEATHER = 4;

	private final Client client;

	// Vertex positions projected on the screen.
	private final int[] projectedVerticesX = new int[6500];
	private final int[] projectedVerticesY = new int[6500];

	// Window boundaries for the ingame world
	private int clipX1;
	private int clipY1;
	private int clipX2;
	private int clipY2;

	// Boundaries for the outline
	private int croppedX1;
	private int croppedY1;
	private int croppedX2;
	private int croppedY2;

	// Pixels that would be rendered to by the model
	private final OutlineMask mask = new OutlineMask();

	// An array of pixel groups ordered by distance for each outline width and feather.
	// These are calculated once upon first usage and then stored here to skip reevaluation.
	private OutlineMask.Group[][][] precomputedGroups = new OutlineMask.Group[0][][];

	@Inject
	private ModelOutlineRenderer(Client client)
	{
		this.client = client;
	}

	/**
	 * Determine if a triangle goes counter clockwise
	 *
	 * @return Returns true if the triangle goes counter clockwise and should be culled, otherwise false
	 */
	private static boolean cullFace(int x1, int y1, int x2, int y2, int x3, int y3)
	{
		return (y2 - y1) * (x3 - x2) - (x2 - x1) * (y3 - y2) <= 0;
	}

	/**
	 * Get an array of pixel outline groups ordered by distance for a specific outline width.
	 *
	 * @param outlineWidth The outline width.
	 * @param feather The feather of the outline.
	 * @return Returns the list of groups.
	 */
	private OutlineMask.Group[] getPriorityList(int outlineWidth, int feather)
	{
		if (precomputedGroups.length <= outlineWidth)
		{
			precomputedGroups = Arrays.copyOf(precomputedGroups, outlineWidth + 1);
		}
		if (precomputedGroups[outlineWidth] == null)
		{
			precomputedGroups[outlineWidth] = new OutlineMask.Group[feather + 1][];
		}
		else if (precomputedGroups[outlineWidth].length <= feather)
		{
			precomputedGroups[outlineWidth] = Arrays.copyOf(precomputedGroups[outlineWidth], feather + 1);
		}

		if (precomputedGroups[outlineWidth][feather] == null)
		{
			double fadedDistance = (double) feather / MAX_FEATHER * (outlineWidth - 0.5);
			List<OutlineMask.Group> ps = new ArrayList<>();
			for (int x = 0; x <= outlineWidth; x++)
			{
				for (int y = 0; y <= outlineWidth; y++)
				{
					if (x == 0 && y == 0)
					{
						continue;
					}

					double dist = Math.hypot(x, y);
					if (dist > outlineWidth)
					{
						continue;
					}

					double outerDist = outlineWidth - dist + 0.5;
					double multipliedAlpha = outerDist < fadedDistance ? outerDist / fadedDistance : 1.0;
					ps.add(new OutlineMask.Group(x, y, multipliedAlpha));
				}
			}
			ps.sort(Comparator.comparingInt(p -> p.dx * p.dx + p.dy * p.dy));
			precomputedGroups[outlineWidth][feather] = ps.toArray(new OutlineMask.Group[0]);
		}
		return precomputedGroups[outlineWidth][feather];
	}

	/**
	 * Simulates rasterization of a triangle and marks pixels visited.
	 *
	 * @param x1 The x position of the first vertex in the triangle
	 * @param y1 The y position of the first vertex in the triangle
	 * @param x2 The x position of the second vertex in the triangle
	 * @param y2 The y position of the second vertex in the triangle
	 * @param x3 The x position of the third vertex in the triangle
	 * @param y3 The y position of the third vertex in the triangle
	 */
	private void simulateTriangleRasterizationForOutline(
		int x1, int y1, int x2, int y2, int x3, int y3)
	{
		// Swap vertices so y1 <= y2 <= y3 using bubble sort
		if (y1 > y2)
		{
			int yp = y1;
			int xp = x1;
			y1 = y2;
			y2 = yp;
			x1 = x2;
			x2 = xp;
		}
		if (y2 > y3)
		{
			int yp = y2;
			int xp = x2;
			y2 = y3;
			y3 = yp;
			x2 = x3;
			x3 = xp;
		}
		if (y1 > y2)
		{
			int yp = y1;
			int xp = x1;
			y1 = y2;
			y2 = yp;
			x1 = x2;
			x2 = xp;
		}

		if (y1 == y3 || y1 > clipY2 || y3 < clipY1)
		{
			// No rows of pixels are covered, or all points are outside clip boundaries
			return;
		}

		int slope1 = 0;
		if (y1 != y2)
		{
			slope1 = (x2 - x1 << 14) / (y2 - y1);
		}

		int slope2 = 0;
		if (y3 != y2)
		{
			slope2 = (x3 - x2 << 14) / (y3 - y2);
		}

		int slope3 = 0;
		if (y1 != y3)
		{
			slope3 = (x1 - x3 << 14) / (y1 - y3);
		}

		if (y2 > clipY2)
		{
			y2 = clipY2;
		}
		if (y3 > clipY2)
		{
			y3 = clipY2;
		}
		if (y1 == y3)
		{
			return;
		}

		x1 <<= 14;
		x2 <<= 14;
		x3 = x1;

		if (y1 < clipY1)
		{
			x3 -= (y1 - clipY1) * slope3;
			x1 -= (y1 - clipY1) * slope1;
			y1 = clipY1;
		}
		if (y2 < clipY1)
		{
			x2 -= (y2 - clipY1) * slope2;
			y2 = clipY1;
		}

		int pixelY = y1;
		int height1 = y2 - y1;
		int height2 = y3 - y2;
		if (y1 != y2 && slope3 < slope1 || y1 == y2 && slope3 > slope2)
		{
			while (height1-- > 0)
			{
				mask.add(Math.max(x3 >> 14, clipX1), Math.min(x1 >> 14, clipX2), pixelY);
				x3 += slope3;
				x1 += slope1;
				pixelY++;
			}

			while (height2-- > 0)
			{
				mask.add(Math.max(x3 >> 14, clipX1), Math.min(x2 >> 14, clipX2), pixelY);
				x3 += slope3;
				x2 += slope2;
				pixelY++;
			}
		}
		else
		{
			while (height1-- > 0)
			{
				mask.add(Math.max(x1 >> 14, clipX1), Math.min(x3 >> 14, clipX2), pixelY);
				x1 += slope1;
				x3 += slope3;
				pixelY++;
			}

			while (height2-- > 0)
			{
				mask.add(Math.max(x2 >> 14, clipX1), Math.min(x3 >> 14, clipX2), pixelY);
				x3 += slope3;
				x2 += slope2;
				pixelY++;
			}
		}
	}

	/**
	 * Translates the vertices 3D points to the screen canvas 2D points.
	 *
	 * @param localX The local x position of the vertices.
	 * @param localY The local y position of the vertices.
	 * @param localZ The local z position of the vertices.
	 * @param vertexOrientation The orientation of the vertices.
	 * @return Returns true if any of them are inside the clip area, otherwise false.
	 */
	private boolean projectVertices(WorldView wv, Model model, int localX, int localY, int localZ, final int vertexOrientation)
	{
		final int vertexCount = model.getVerticesCount();
		Perspective.modelToCanvas(client, wv,
			vertexCount,
			localX, localY, localZ,
			vertexOrientation,
			model.getVerticesX(), model.getVerticesZ(), model.getVerticesY(),
			projectedVerticesX, projectedVerticesY);

		boolean anyVisible = false;

		for (int i = 0; i < vertexCount; i++)
		{
			int x = projectedVerticesX[i];
			int y = projectedVerticesY[i];

			if (y != Integer.MIN_VALUE)
			{
				boolean visibleX = x >= clipX1 && x < clipX2;
				boolean visibleY = y >= clipY1 && y < clipY2;
				anyVisible |= visibleX && visibleY;

				croppedX1 = Math.min(croppedX1, x);
				croppedX2 = Math.max(croppedX2, x + 1);
				croppedY1 = Math.min(croppedY1, y);
				croppedY2 = Math.max(croppedY2, y + 1);
			}
			else
			{
				// Vertex is too close or behind camera and isn't rendered
				projectedVerticesY[i] = Integer.MIN_VALUE;
			}
		}

		return anyVisible;
	}

	/**
	 * Simulates rendering of the model and marks every pixel visited.
	 */
	private void simulateModelRasterizationForOutline(Model model)
	{
		final int triangleCount = model.getFaceCount();
		final int[] indices1 = model.getFaceIndices1();
		final int[] indices2 = model.getFaceIndices2();
		final int[] indices3 = model.getFaceIndices3();
		final byte[] triangleTransparencies = model.getFaceTransparencies();

		for (int i = 0; i < triangleCount; i++)
		{
			if (projectedVerticesY[indices1[i]] != Integer.MIN_VALUE &&
				projectedVerticesY[indices2[i]] != Integer.MIN_VALUE &&
				projectedVerticesY[indices3[i]] != Integer.MIN_VALUE &&
				// 254 and 255 counts as fully transparent
				(triangleTransparencies == null || (triangleTransparencies[i] & 255) < 254))
			{
				final int index1 = indices1[i];
				final int index2 = indices2[i];
				final int index3 = indices3[i];
				final int v1x = projectedVerticesX[index1];
				final int v1y = projectedVerticesY[index1];
				final int v2x = projectedVerticesX[index2];
				final int v2y = projectedVerticesY[index2];
				final int v3x = projectedVerticesX[index3];
				final int v3y = projectedVerticesY[index3];

				if (!cullFace(v1x, v1y, v2x, v2y, v3x, v3y))
				{
					simulateTriangleRasterizationForOutline(v1x, v1y, v2x, v2y, v3x, v3y);
				}
			}
		}
	}

	/**
	 * Draws an outline around a model to an image
	 *
	 * @param localX The local x position of the model
	 * @param localY The local y position of the model
	 * @param localZ The local z position of the model
	 * @param orientation The orientation of the model
	 * @param outlineWidth The width of the outline
	 * @param color The color of the outline
	 */
	private void drawModelOutline(WorldView wv, Model model,
		int localX, int localY, int localZ, int orientation,
		int outlineWidth, Color color, int feather)
	{
		if (outlineWidth <= 0 || color.getAlpha() == 0 || model == null)
		{
			return;
		}

		if (outlineWidth > MAX_OUTLINE_WIDTH)
		{
			outlineWidth = MAX_OUTLINE_WIDTH;
		}

		if (feather < 0)
		{
			feather = 0;
		}
		else if (feather > MAX_FEATHER)
		{
			feather = MAX_FEATHER;
		}

		croppedX1 = Integer.MAX_VALUE;
		croppedX2 = Integer.MIN_VALUE;
		croppedY1 = Integer.MAX_VALUE;
		croppedY2 = Integer.MIN_VALUE;

		clipX1 = client.getViewportXOffset();
		clipY1 = client.getViewportYOffset();
		clipX2 = client.getViewportWidth() + clipX1;
		clipY2 = client.getViewportHeight() + clipY1;

		if (!projectVertices(wv, model, localX, localY, localZ, orientation))
		{
			// No vertex of the model is visible on the screen, so we can
			// assume there are no parts of the model to outline.
			return;
		}

		croppedX1 = Math.max(croppedX1 - outlineWidth, clipX1);
		croppedX2 = Math.min(croppedX2 + outlineWidth, clipX2);
		croppedY1 = Math.max(croppedY1 - outlineWidth, clipY1);
		croppedY2 = Math.min(croppedY2 + outlineWidth, clipY2);
		mask.reset(croppedX1, croppedY1, croppedX2, croppedY2);

		simulateModelRasterizationForOutline(model);

		MainBufferProvider bufferProvider = (MainBufferProvider) client.getBufferProvider();
		BufferedImage image = (BufferedImage) bufferProvider.getImage();
		int imageWidth = image.getWidth();
		int[] imageData = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		// The distance of each pixel only matters for the feather, which has no effect on outlineWidth == 1
		if (color.getAlpha() == 255 && outlineWidth <= 10 && (feather == 0 || outlineWidth == 1))
		{
			mask.draw(imageData, imageWidth, outlineWidth, color.getRGB());
		}
		else
		{
			mask.blend(imageData, imageWidth, outlineWidth, color, getPriorityList(outlineWidth, feather));
		}
	}

	public void drawOutline(Actor actor, int outlineWidth, Color color, int feather)
	{
		LocalPoint lp = actor.getLocalLocation();
		if (lp != null)
		{
			WorldView wv = actor.getWorldView();
			drawModelOutline(wv, actor.getModel(), lp.getX(), lp.getY(),
				Perspective.getFootprintTileHeight(client, lp, wv.getPlane(), actor.getFootprintSize()) - actor.getAnimationHeightOffset(),
				actor.getCurrentOrientation(), outlineWidth, color, feather);
		}
	}

	private void drawOutline(GameObject gameObject, int outlineWidth, Color color, int feather)
	{
		Renderable renderable = gameObject.getRenderable();
		if (renderable != null)
		{
			Model model = renderable instanceof Model ? (Model) renderable : renderable.getModel();
			if (model != null)
			{
				drawModelOutline(gameObject.getWorldView(), model, gameObject.getX(), gameObject.getY(), gameObject.getZ() - renderable.getAnimationHeightOffset(),
					gameObject.getModelOrientation(), outlineWidth, color, feather);
			}
		}
	}

	private void drawOutline(GroundObject groundObject, int outlineWidth, Color color, int feather)
	{
		Renderable renderable = groundObject.getRenderable();
		if (renderable != null)
		{
			Model model = renderable instanceof Model ? (Model) renderable : renderable.getModel();
			if (model != null)
			{
				drawModelOutline(groundObject.getWorldView(), model, groundObject.getX(), groundObject.getY(), groundObject.getZ() - renderable.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}
	}

	private void drawOutline(ItemLayer itemLayer, int outlineWidth, Color color, int feather)
	{
		Renderable bottomRenderable = itemLayer.getBottom();
		if (bottomRenderable != null)
		{
			Model model = bottomRenderable instanceof Model ? (Model) bottomRenderable : bottomRenderable.getModel();
			if (model != null)
			{
				drawModelOutline(itemLayer.getWorldView(), model, itemLayer.getX(), itemLayer.getY(), itemLayer.getZ() - itemLayer.getHeight(),
					0, outlineWidth, color, feather);
			}
		}

		Renderable middleRenderable = itemLayer.getMiddle();
		if (middleRenderable != null)
		{
			Model model = middleRenderable instanceof Model ? (Model) middleRenderable : middleRenderable.getModel();
			if (model != null)
			{
				drawModelOutline(itemLayer.getWorldView(), model, itemLayer.getX(), itemLayer.getY(), itemLayer.getZ() - itemLayer.getHeight(),
					0, outlineWidth, color, feather);
			}
		}

		Renderable topRenderable = itemLayer.getTop();
		if (topRenderable != null)
		{
			Model model = topRenderable instanceof Model ? (Model) topRenderable : topRenderable.getModel();
			if (model != null)
			{
				drawModelOutline(itemLayer.getWorldView(), model, itemLayer.getX(), itemLayer.getY(), itemLayer.getZ() - itemLayer.getHeight(),
					0, outlineWidth, color, feather);
			}
		}
	}

	private void drawOutline(DecorativeObject decorativeObject, int outlineWidth, Color color, int feather)
	{
		Renderable renderable1 = decorativeObject.getRenderable();
		if (renderable1 != null)
		{
			Model model = renderable1 instanceof Model ? (Model) renderable1 : renderable1.getModel();
			if (model != null)
			{
				drawModelOutline(decorativeObject.getWorldView(), model,
					decorativeObject.getX() + decorativeObject.getXOffset(),
					decorativeObject.getY() + decorativeObject.getYOffset(),
					decorativeObject.getZ() - renderable1.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}

		Renderable renderable2 = decorativeObject.getRenderable2();
		if (renderable2 != null)
		{
			Model model = renderable2 instanceof Model ? (Model) renderable2 : renderable2.getModel();
			if (model != null)
			{
				// Offset is not used for the second model
				drawModelOutline(decorativeObject.getWorldView(), model,
					decorativeObject.getX() + decorativeObject.getXOffset2(),
					decorativeObject.getY() + decorativeObject.getYOffset2(),
					decorativeObject.getZ() - renderable2.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}
	}

	private void drawOutline(WallObject wallObject, int outlineWidth, Color color, int feather)
	{
		Renderable renderable1 = wallObject.getRenderable1();
		if (renderable1 != null)
		{
			Model model = renderable1 instanceof Model ? (Model) renderable1 : renderable1.getModel();
			if (model != null)
			{
				drawModelOutline(wallObject.getWorldView(), model, wallObject.getX(), wallObject.getY(), wallObject.getZ() - renderable1.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}

		Renderable renderable2 = wallObject.getRenderable2();
		if (renderable2 != null)
		{
			Model model = renderable2 instanceof Model ? (Model) renderable2 : renderable2.getModel();
			if (model != null)
			{
				drawModelOutline(wallObject.getWorldView(), model, wallObject.getX(), wallObject.getY(), wallObject.getZ() - renderable2.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}
	}

	public void drawOutline(TileObject tileObject, int outlineWidth, Color color, int feather)
	{
		if (tileObject instanceof GameObject)
		{
			drawOutline((GameObject) tileObject, outlineWidth, color, feather);
		}
		else if (tileObject instanceof GroundObject)
		{
			drawOutline((GroundObject) tileObject, outlineWidth, color, feather);
		}
		else if (tileObject instanceof ItemLayer)
		{
			drawOutline((ItemLayer) tileObject, outlineWidth, color, feather);
		}
		else if (tileObject instanceof DecorativeObject)
		{
			drawOutline((DecorativeObject) tileObject, outlineWidth, color, feather);
		}
		else if (tileObject instanceof WallObject)
		{
			drawOutline((WallObject) tileObject, outlineWidth, color, feather);
		}
	}

	public void drawOutline(ItemLayer layer, TileItem item, int outlineWidth, Color color, int feather)
	{
		Model model = item.getModel();
		if (model != null)
		{
			drawModelOutline(layer.getWorldView(), model, layer.getX(), layer.getY(), layer.getZ() - layer.getHeight(),
				0, outlineWidth, color, feather);
		}
	}

	public void drawOutline(GraphicsObject graphicsObject, int outlineWidth, Color color, int feather)
	{
		LocalPoint lp = graphicsObject.getLocation();
		if (lp != null)
		{
			Model model = graphicsObject.getModel();
			if (model != null)
			{
				drawModelOutline(graphicsObject.getWorldView(), model, lp.getX(), lp.getY(), graphicsObject.getZ() - graphicsObject.getAnimationHeightOffset(),
					0, outlineWidth, color, feather);
			}
		}
	}

	public void drawOutline(RuneLiteObject runeLiteObject, int outlineWidth, Color color, int feather)
	{
		LocalPoint lp = runeLiteObject.getLocation();
		if (lp != null)
		{
			Model model = runeLiteObject.getModel();
			if (model != null)
			{
				int worldView = runeLiteObject.getWorldView();
				WorldView wv = client.getWorldView(worldView);
				if (wv != null)
				{
					drawModelOutline(wv, model, lp.getX(), lp.getY(), runeLiteObject.getZ(),
						runeLiteObject.getOrientation(), outlineWidth, color, feather);
				}
			}
		}
	}
}
