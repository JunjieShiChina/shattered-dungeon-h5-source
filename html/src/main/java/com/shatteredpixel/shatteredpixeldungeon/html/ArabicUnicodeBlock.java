// SPDX-License-Identifier: GPL-3.0-or-later
package com.shatteredpixel.shatteredpixeldungeon.html;

/** The Unicode block test used by upstream Arabic text layout. */
public final class ArabicUnicodeBlock {

	public static final ArabicUnicodeBlock ARABIC = new ArabicUnicodeBlock();

	private ArabicUnicodeBlock() {
	}

	public static ArabicUnicodeBlock of(char character) {
		return character >= '\u0600' && character <= '\u06ff' ? ARABIC : null;
	}
}
