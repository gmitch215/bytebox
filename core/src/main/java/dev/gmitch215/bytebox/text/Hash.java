package dev.gmitch215.bytebox.text;

/**
 * The bodies {@link WasmOptimizationPlugin} gives the char hashes: four code units per step, with
 * the same {@code int} overflow as the sequential loop.
 *
 * @since 1.0.4
 */
final class Hash {

	private Hash() {}

	static int array(char[] chars) {
		return chars == null ? 0 : chars(chars, 1);
	}

	static int chars(char[] chars, int hash) {
		int i = 0;
		for (; i < chars.length - 3; i += 4) {
			hash =
				hash * 923521 +
				chars[i] * 29791 +
				chars[i + 1] * 961 +
				chars[i + 2] * 31 +
				chars[i + 3];
		}
		for (; i < chars.length; ++i) {
			hash = hash * 31 + chars[i];
		}
		return hash;
	}
}
