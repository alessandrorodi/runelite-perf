/*
 * Copyright (c) 2026, runelite-perf contributors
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
package perflab.sim;

import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MainBufferProvider;
import net.runelite.api.WorldView;
import net.runelite.api.widgets.Widget;

/**
 * Camera, viewport and canvas state. Nothing here starts, loads or talks to a game client.
 */
public abstract class SimClient implements Client
{
	private static final double UNIT14 = Math.PI / 8192;

	private int width;
	private int height;
	private int cameraX;
	private int cameraY;
	private int cameraZ;
	private int pitch;
	private int scale;
	private int yaw;
	private boolean gpu;
	private SimWorldView worldView;
	private Buffer buffer;

	public static SimClient create(int width, int height, boolean gpu)
	{
		SimClient c = Stubs.create(SimClient.class);
		c.width = width;
		c.height = height;
		c.gpu = gpu;
		c.worldView = SimWorldView.create(7);
		c.buffer = Stubs.create(Buffer.class);
		// The GPU plugin blends the interface with GL_ONE, which is only right for premultiplied colors.
		c.buffer.image = new BufferedImage(width, height, gpu ? BufferedImage.TYPE_INT_ARGB_PRE : BufferedImage.TYPE_INT_RGB);
		c.buffer.pixels = ((DataBufferInt) c.buffer.image.getRaster().getDataBuffer()).getData();
		c.view(0, 0);
		return c;
	}

	/**
	 * Point the camera at the middle of the scene. Yaw advances by {@code turn} 1/16384ths of a
	 * circle per step. Pitch and zoom repeat every 16 steps, so that any run of iterations sees
	 * the same mix of views.
	 */
	public void view(int step, int turn)
	{
		double phase = 2 * Math.PI * (step & 15) / 16;
		this.yaw = step * turn & 0x3fff;
		this.pitch = (int) (3000 + 700 * Math.sin(phase));
		this.scale = (int) (700 + 200 * Math.cos(phase));
		double back = 2200 * Math.cos(pitch * UNIT14);
		cameraX = (int) (52 * 128 + back * Math.sin(this.yaw * UNIT14));
		cameraY = (int) (52 * 128 - back * Math.cos(this.yaw * UNIT14));
		cameraZ = (int) (-2200 * Math.sin(pitch * UNIT14));
	}

	public BufferedImage canvas()
	{
		return buffer.image;
	}

	@Override
	public boolean isClientThread()
	{
		return true;
	}

	@Override
	public String getLauncherDisplayName()
	{
		return null;
	}

	@Override
	public GameState getGameState()
	{
		return GameState.LOGGED_IN;
	}

	@Override
	public boolean isResized()
	{
		return true;
	}

	@Override
	public boolean isMenuOpen()
	{
		return false;
	}

	@Override
	public boolean isWidgetSelected()
	{
		return false;
	}

	@Override
	public int getTopLevelInterfaceId()
	{
		return 0;
	}

	@Override
	public Widget getWidget(int componentId)
	{
		return null;
	}

	@Override
	public int getCanvasWidth()
	{
		return width;
	}

	@Override
	public int getCanvasHeight()
	{
		return height;
	}

	@Override
	public Dimension getRealDimensions()
	{
		return new Dimension(width, height);
	}

	@Override
	public boolean isGpu()
	{
		return gpu;
	}

	@Override
	public WorldView getTopLevelWorldView()
	{
		return worldView;
	}

	@Override
	public WorldView getWorldView(int id)
	{
		return worldView;
	}

	@Override
	public int getCameraX()
	{
		return cameraX;
	}

	@Override
	public int getCameraY()
	{
		return cameraY;
	}

	@Override
	public int getCameraZ()
	{
		return cameraZ;
	}

	@Override
	public int getCameraPitch()
	{
		return pitch;
	}

	@Override
	public int getCameraYaw()
	{
		return yaw;
	}

	@Override
	public float getCameraFpX()
	{
		return cameraX;
	}

	@Override
	public float getCameraFpY()
	{
		return cameraY;
	}

	@Override
	public float getCameraFpZ()
	{
		return cameraZ;
	}

	@Override
	public float getCameraFpPitch()
	{
		return (float) (pitch * UNIT14);
	}

	@Override
	public float getCameraFpYaw()
	{
		return (float) (yaw * UNIT14);
	}

	@Override
	public int getScale()
	{
		return scale;
	}

	@Override
	public int getViewportWidth()
	{
		return width - 90;
	}

	@Override
	public int getViewportHeight()
	{
		return height - 60;
	}

	@Override
	public int getViewportXOffset()
	{
		return 7;
	}

	@Override
	public int getViewportYOffset()
	{
		return 23;
	}

	@Override
	public MainBufferProvider getBufferProvider()
	{
		return buffer;
	}

	public abstract static class Buffer implements MainBufferProvider
	{
		private BufferedImage image;
		private int[] pixels;

		@Override
		public Image getImage()
		{
			return image;
		}

		@Override
		public int[] getPixels()
		{
			return pixels;
		}

		@Override
		public int getWidth()
		{
			return image.getWidth();
		}

		@Override
		public int getHeight()
		{
			return image.getHeight();
		}
	}
}
