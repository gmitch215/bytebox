package dev.gmitch215.bytebox.text;

import java.util.Locale;
import org.teavm.backend.wasm.TeaVMWasmGCHost;
import org.teavm.backend.wasm.model.instruction.WasmFloatType;
import org.teavm.backend.wasm.model.instruction.WasmFloatUnaryOperation;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodReference;
import org.teavm.model.ValueType;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/**
 * Speeds up three hot paths on the WasmGC backend and does nothing on any other.
 *
 * <p>{@code Math.sqrt}, {@code Math.ceil} and {@code Math.floor} compile to the native instruction
 * instead of a JavaScript import, and {@code String.hashCode} and {@code Arrays.hashCode(char[])}
 * take their bodies from {@link Hash}. Found through {@code META-INF/services}, by the compiler.
 *
 * @since 1.0.4
 */
public final class WasmOptimizationPlugin implements TeaVMPlugin, ClassHolderTransformer {

	@Override
	public void install(TeaVMHost host) {
		var wasm = host.getExtension(TeaVMWasmGCHost.class);
		if (wasm == null) return;
		host.add(this);
		wasm.contributeToCodeGen((context, registry) -> {
			for (var operation : new WasmFloatUnaryOperation[] {
				WasmFloatUnaryOperation.SQRT,
				WasmFloatUnaryOperation.CEIL,
				WasmFloatUnaryOperation.FLOOR
			}) {
				var name = operation.name().toLowerCase(Locale.ROOT);
				registry
					.inlineIntrinsics()
					.registerIntrinsic(
						new MethodReference(Math.class, name, double.class, double.class),
						(invocation, intrinsicContext, builder) -> {
							intrinsicContext.generate(builder, invocation.getArguments().get(0));
							builder.floatUnary(WasmFloatType.FLOAT64, operation);
						}
					);
			}
		});
	}

	@Override
	public void transformClass(ClassHolder cls, ClassHolderTransformerContext context) {
		if (cls.getName().equals("java.util.Arrays")) {
			var method = cls.getMethod(new MethodDescriptor("hashCode", char[].class, int.class));
			if (method == null || method.getProgram() == null) return;
			var emitter = ProgramEmitter.create(method, context.getHierarchy());
			emitter
				.invoke(Hash.class, "array", int.class, emitter.var(1, char[].class))
				.returnValue();
		} else if (cls.getName().equals("java.lang.String")) {
			var method = cls.getMethod(new MethodDescriptor("hashCode", int.class));
			var field = cls.getField("hashCode");
			var characters = cls.getField("characters");
			if (
				method == null ||
				method.getProgram() == null ||
				field == null ||
				!field.getType().equals(ValueType.INTEGER) ||
				characters == null ||
				!characters.getType().equals(ValueType.parse(char[].class))
			) return;
			var emitter = ProgramEmitter.create(method, context.getHierarchy());
			var self = emitter.var(0, String.class);
			var cached = self.getField("hashCode", int.class);
			emitter.when(cached.isEqualTo(emitter.constant(0))).thenDo(() -> {
				var chars = self.getField("characters", char[].class);
				var hash = emitter.invoke(
					Hash.class,
					"chars",
					int.class,
					chars,
					emitter.constant(0)
				);
				self.setField("hashCode", hash);
				hash.returnValue();
			});
			cached.returnValue();
		}
	}
}
