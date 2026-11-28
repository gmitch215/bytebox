package dev.gmitch215.bytebox.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HashTest {

	@Test
	void matchesJavaHashes() {
		assertEquals(0, Hash.array(null));
		assertEquals(0, Hash.chars(new char[] { 0, 0, 0, 0 }, 0));
		Random random = new Random(31);
		for (int length = 0; length < 512; ++length) {
			char[] chars = new char[length];
			for (int i = 0; i < length; ++i) {
				chars[i] = (char) random.nextInt(65536);
			}
			assertEquals(Arrays.hashCode(chars), Hash.array(chars));
			assertEquals(new String(chars).hashCode(), Hash.chars(chars, 0));
		}
	}
}
