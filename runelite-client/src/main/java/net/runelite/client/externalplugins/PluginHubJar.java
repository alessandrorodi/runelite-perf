/*
 * Copyright (c) 2019 Abex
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
package net.runelite.client.externalplugins;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import java.util.zip.ZipException;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Reads the entries of a jar which is already in memory. The entries stay compressed until they are read.
 */
class PluginHubJar
{
	private static final int END_HEADER = 0x06054b50;
	private static final int END_HEADER_SIZE = 22;
	private static final int CENTRAL_HEADER = 0x02014b50;
	private static final int CENTRAL_HEADER_SIZE = 46;
	private static final int LOCAL_HEADER = 0x04034b50;
	private static final int LOCAL_HEADER_SIZE = 30;
	private static final int STORED = 0;
	private static final int DEFLATED = 8;
	private static final long MAX_COMPRESSION_RATIO = 1032;

	private static final String MANIFEST = "META-INF/MANIFEST.MF";
	private static final int FIRST_VERSION = 9;

	@RequiredArgsConstructor
	private static class Entry
	{
		private final int method;
		private final int compressedSize;
		private final int size;
		private final int headerOffset;
	}

	private final ByteBuffer data;
	private final Map<String, Entry> entries = new HashMap<>();
	private final boolean multiRelease;
	private final String urlPrefix;

	@Getter
	@Nullable
	private final Manifest manifest;

	private final URLStreamHandler urlHandler = new URLStreamHandler()
	{
		@Override
		protected URLConnection openConnection(URL url) throws IOException
		{
			return PluginHubJar.this.openConnection(url);
		}
	};

	/**
	 * @param url the location of the jar, which is only used to name its entries
	 */
	PluginHubJar(byte[] bytes, URL url) throws IOException
	{
		data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
		urlPrefix = url + "!/";

		try
		{
			readEntries();
		}
		catch (IndexOutOfBoundsException | IllegalArgumentException e)
		{
			throw corrupt(e);
		}

		Entry manifestEntry = entries.get(MANIFEST);
		manifest = manifestEntry == null ? null : new Manifest(new ByteArrayInputStream(read(manifestEntry)));
		multiRelease = manifest != null
			&& "true".equalsIgnoreCase(manifest.getMainAttributes().getValue(Attributes.Name.MULTI_RELEASE));
	}

	private void readEntries() throws IOException
	{
		int end = data.capacity() - END_HEADER_SIZE;
		while (end >= 0 && data.getInt(end) != END_HEADER)
		{
			end--;
		}
		if (end < 0)
		{
			throw new ZipException("not a jar");
		}

		int count = Short.toUnsignedInt(data.getShort(end + 10));
		int offset = data.getInt(end + 16);
		for (int i = 0; i < count; i++)
		{
			if (data.getInt(offset) != CENTRAL_HEADER)
			{
				throw new ZipException("bad central directory");
			}

			int nameLength = Short.toUnsignedInt(data.getShort(offset + 28));
			int extraLength = Short.toUnsignedInt(data.getShort(offset + 30));
			int commentLength = Short.toUnsignedInt(data.getShort(offset + 32));
			String name = new String(data.array(), offset + CENTRAL_HEADER_SIZE, nameLength, StandardCharsets.UTF_8);
			entries.put(name, new Entry(
				Short.toUnsignedInt(data.getShort(offset + 10)),
				data.getInt(offset + 20),
				data.getInt(offset + 24),
				data.getInt(offset + 42)));
			offset += CENTRAL_HEADER_SIZE + nameLength + extraLength + commentLength;
		}
	}

	private static ZipException corrupt(Exception cause)
	{
		ZipException exception = new ZipException("corrupt jar");
		exception.initCause(cause);
		return exception;
	}

	/**
	 * Get the name of the entry to use on this Java version, in the same way as a {@link java.net.URLClassLoader} does
	 */
	private String resolveVersion(String name)
	{
		if (multiRelease && !name.startsWith("META-INF/"))
		{
			for (int version = Runtime.version().feature(); version >= FIRST_VERSION; version--)
			{
				String versioned = "META-INF/versions/" + version + "/" + name;
				if (entries.containsKey(versioned))
				{
					return versioned;
				}
			}
		}
		return name;
	}

	@Nullable
	private Entry find(String name)
	{
		// directories can be found without the trailing slash
		Entry entry = entries.get(name);
		return entry == null ? entries.get(name + "/") : entry;
	}

	/**
	 * Read an entry
	 *
	 * @return null if there is no such entry
	 */
	@Nullable
	byte[] read(String name) throws IOException
	{
		Entry entry = find(resolveVersion(name));
		return entry == null ? null : read(entry);
	}

	private byte[] read(Entry entry) throws IOException
	{
		try
		{
			if (data.getInt(entry.headerOffset) != LOCAL_HEADER)
			{
				throw new ZipException("bad local header");
			}

			int offset = entry.headerOffset + LOCAL_HEADER_SIZE
				+ Short.toUnsignedInt(data.getShort(entry.headerOffset + 26))
				+ Short.toUnsignedInt(data.getShort(entry.headerOffset + 28));
			if (entry.compressedSize < 0 || entry.compressedSize > data.capacity() - offset
				|| entry.size > entry.compressedSize * MAX_COMPRESSION_RATIO)
			{
				// don't try to allocate it
				throw new ZipException("bad entry size");
			}

			byte[] out = new byte[entry.size];
			if (entry.method == STORED)
			{
				System.arraycopy(data.array(), offset, out, 0, out.length);
				return out;
			}
			else if (entry.method != DEFLATED)
			{
				throw new ZipException("unsupported compression method " + entry.method);
			}

			Inflater inflater = new Inflater(true);
			try
			{
				inflater.setInput(data.array(), offset, entry.compressedSize);
				int length = 0;
				while (length < out.length)
				{
					int read = inflater.inflate(out, length, out.length - length);
					if (read == 0)
					{
						throw new ZipException("truncated entry");
					}
					length += read;
				}
				return out;
			}
			finally
			{
				inflater.end();
			}
		}
		catch (DataFormatException | IndexOutOfBoundsException | NegativeArraySizeException e)
		{
			throw corrupt(e);
		}
	}

	/**
	 * Get a url for an entry, which reads the entry from memory
	 *
	 * @return null if there is no such entry
	 */
	@Nullable
	URL getUrl(String name)
	{
		String resolved = resolveVersion(name);
		if (find(resolved) == null)
		{
			return null;
		}

		try
		{
			String path = new URI(null, null, "/" + resolved, null).getRawPath().substring(1);
			return new URL("jar", "", -1, urlPrefix + path, urlHandler);
		}
		catch (URISyntaxException | IOException e)
		{
			return null;
		}
	}

	private URLConnection openConnection(URL url) throws IOException
	{
		// urls which are made relative to one of ours also end up here
		String file = url.getFile();
		if (!file.startsWith(urlPrefix))
		{
			return new URL(url.toExternalForm()).openConnection();
		}

		byte[] bytes;
		try
		{
			bytes = read(new URI("/" + file.substring(urlPrefix.length())).getPath().substring(1));
		}
		catch (URISyntaxException e)
		{
			throw new IOException(e);
		}
		if (bytes == null)
		{
			throw new FileNotFoundException(url.toString());
		}

		return new URLConnection(url)
		{
			@Override
			public void connect()
			{
			}

			@Override
			public InputStream getInputStream()
			{
				return new ByteArrayInputStream(bytes);
			}

			@Override
			public long getContentLengthLong()
			{
				return bytes.length;
			}

			@Override
			public int getContentLength()
			{
				return bytes.length;
			}

			@Override
			public String getContentType()
			{
				return guessContentTypeFromName(file);
			}
		};
	}
}
