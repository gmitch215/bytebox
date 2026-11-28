package dev.gmitch215.bytebox.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.teavm.vm.spi.TeaVMHost;

class WasmOptimizationPluginTest {

	@Test
	void installsNothingWithoutTheWasmGCBackend() {
		var added = new ArrayList<>();
		var host = (TeaVMHost) Proxy.newProxyInstance(
			TeaVMHost.class.getClassLoader(),
			new Class<?>[] { TeaVMHost.class },
			(proxy, method, args) -> {
				if (method.getName().equals("add")) added.add(args[0]);
				return null;
			}
		);

		new WasmOptimizationPlugin().install(host);

		assertEquals(0, added.size());
	}
}
