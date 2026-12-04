package com.seibel.distanthorizons.core.util.objects.pooling;

import it.unimi.dsi.fastutil.chars.CharArrayList;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * A lock-free, fixed-footprint thread-safe string interning pool.
 * Replaces the character-by-character Trie (which allocated a StampedLock and
 * ConcurrentHashMap per character) with a bounded 2-way associative cache.
 */
public class StringPool
{
	public static final StringPool INSTANCE = new StringPool();
	
	/** Must be a power of 2. 65,536 slots ≈ 256 KB fixed array overhead. */
	private static final int TABLE_SIZE = 1 << 16;
	private static final int TABLE_MASK = TABLE_SIZE - 1;
	
	private final AtomicReferenceArray<String> table = new AtomicReferenceArray<>(TABLE_SIZE);
	
	
	//=============//
	// constructor //
	//=============//
	
	private StringPool() {}
	
	
	//===================//
	// get pooled string //
	//===================//
	
	public String getPooledString(CharArrayList chars) { return this.getPooledString(chars, 0, chars.size()); }
	
	public String getPooledString(CharArrayList chars, int offset, int length)
	{
		if (length == 0)
		{
			return "";
		}
		if (offset < 0 || length < 0 || offset + length > chars.size())
		{
			throw new IndexOutOfBoundsException("offset=" + offset + ", length=" + length + ", size=" + chars.size());
		}
		
		char[] elements = chars.elements();
		int hash = computeHash(elements, offset, length);
		int idx1 = hash & TABLE_MASK;
		int idx2 = (hash ^ (hash >>> 16)) & TABLE_MASK;
		
		String existing1 = this.table.get(idx1);
		if (existing1 != null && matches(existing1, elements, offset, length))
		{
			return existing1;
		}
		
		if (idx2 != idx1)
		{
			String existing2 = this.table.get(idx2);
			if (existing2 != null && matches(existing2, elements, offset, length))
			{
				return existing2;
			}
		}
		
		String created = new String(elements, offset, length);
		if (existing1 == null)
		{
			this.table.lazySet(idx1, created);
		}
		else if (idx2 != idx1 && this.table.get(idx2) == null)
		{
			this.table.lazySet(idx2, created);
		}
		else
		{
			this.table.lazySet(idx1, created);
		}
		return created;
	}
	
	private static int computeHash(char[] elements, int offset, int length)
	{
		int h = 0;
		int end = offset + length;
		for (int i = offset; i < end; i++)
		{
			h = 31 * h + elements[i];
		}
		return h;
	}
	
	private static boolean matches(String s, char[] elements, int offset, int length)
	{
		if (s.length() != length)
		{
			return false;
		}
		for (int i = 0; i < length; i++)
		{
			if (s.charAt(i) != elements[offset + i])
			{
				return false;
			}
		}
		return true;
	}
	
	
	//================//
	// helper methods //
	//================//
	
	public void clear()
	{
		for (int i = 0; i < TABLE_SIZE; i++)
		{
			this.table.lazySet(i, null);
		}
	}
	
	public long approximateSize()
	{
		long count = 0;
		for (int i = 0; i < TABLE_SIZE; i++)
		{
			if (this.table.get(i) != null)
			{
				count++;
			}
		}
		return count;
	}
	
}
