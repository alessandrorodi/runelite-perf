/*
 * Copyright (c) 2017, Levi <me@levischuck.com>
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
package net.runelite.client.ui;

import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Singleton
@Slf4j
public class DrawManager
{
	private final List<Runnable> everyFrame = new CopyOnWriteArrayList<>();
	private final Queue<Consumer<Image>> nextFrame = new ConcurrentLinkedQueue<>();
	private final Queue<Consumer<Image>> nextFrameImage = new ConcurrentLinkedQueue<>();

	public void registerEveryFrameListener(Runnable everyFrameListener)
	{
		if (!everyFrame.contains(everyFrameListener))
		{
			everyFrame.add(everyFrameListener);
		}
	}

	public void unregisterEveryFrameListener(Runnable everyFrameListener)
	{
		everyFrame.remove(everyFrameListener);
	}

	public void requestNextFrameListener(Consumer<Image> nextFrameListener)
	{
		nextFrame.add(nextFrameListener);
	}

	/**
	 * Request an image of the next frame, like {@link #requestNextFrameListener}, but without making the client wait
	 * for the image. The consumer may be called a few frames later, and on any thread.
	 */
	public void requestNextFrameImage(Consumer<Image> consumer)
	{
		nextFrameImage.add(consumer);
	}

	public void processDrawComplete(Supplier<Image> imageSupplier)
	{
		processDrawComplete(imageSupplier, consumer -> consumer.accept(imageSupplier.get()));
	}

	/**
	 * @param imageSupplier returns an image of the frame
	 * @param imageReader passes an image of the frame to a consumer, later and on any thread
	 */
	public void processDrawComplete(Supplier<Image> imageSupplier, Consumer<Consumer<Image>> imageReader)
	{
		for (Runnable everyFrameListener : everyFrame)
		{
			try
			{
				everyFrameListener.run();
			}
			catch (Exception e)
			{
				log.error("Error in draw consumer", e);
			}
		}

		Consumer<Image> nextFrameListener = nextFrame.poll();
		Image image = null;
		while (nextFrameListener != null)
		{
			if (image == null)
			{
				try
				{
					image = imageSupplier.get();
				}
				catch (Exception ex)
				{
					log.warn("error getting screenshot", ex);
				}
			}

			if (image == null)
			{
				nextFrame.clear();
				break;
			}

			try
			{
				nextFrameListener.accept(image);
			}
			catch (Exception e)
			{
				log.error("Error in draw consumer", e);
			}
			nextFrameListener = nextFrame.poll();
		}

		processNextFrameImage(imageReader);
	}

	private void processNextFrameImage(Consumer<Consumer<Image>> imageReader)
	{
		if (nextFrameImage.isEmpty())
		{
			return;
		}

		List<Consumer<Image>> consumers = new ArrayList<>();
		for (Consumer<Image> consumer; (consumer = nextFrameImage.poll()) != null; )
		{
			consumers.add(consumer);
		}

		try
		{
			imageReader.accept(image ->
			{
				for (Consumer<Image> consumer : consumers)
				{
					try
					{
						consumer.accept(image);
					}
					catch (Exception e)
					{
						log.error("Error in draw consumer", e);
					}
				}
			});
		}
		catch (Exception ex)
		{
			log.warn("error getting screenshot", ex);
		}
	}
}
