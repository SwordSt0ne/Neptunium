package dev.neptunium.mixin;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ThreadFactory;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Loading, generating and lighting chunks keeps all cores busy. The game only gives the render thread a higher priority
 * if there are more than 4 cores, so on smaller devices it has to share its core with that work.
 */
@Mixin(Util.class)
abstract class UtilMixin {
	/** The same priority as the threads that Sodium uses for building chunks. */
	@Unique
	private static final int NEPTUNIUM$PRIORITY = Thread.NORM_PRIORITY - 2;

	@ModifyArg(
		method = "makeExecutor",
		at = @At(value = "INVOKE", target = "Ljava/util/concurrent/ForkJoinPool;<init>(ILjava/util/concurrent/ForkJoinPool$ForkJoinWorkerThreadFactory;Ljava/lang/Thread$UncaughtExceptionHandler;Z)V")
	)
	private static ForkJoinPool.ForkJoinWorkerThreadFactory neptunium$lowerWorkerPriority(ForkJoinPool.ForkJoinWorkerThreadFactory factory) {
		return pool -> {
			var thread = factory.newThread(pool);
			thread.setPriority(NEPTUNIUM$PRIORITY);
			return thread;
		};
	}

	@ModifyArg(
		method = "makeIoExecutor",
		at = @At(value = "INVOKE", target = "Ljava/util/concurrent/Executors;newCachedThreadPool(Ljava/util/concurrent/ThreadFactory;)Ljava/util/concurrent/ExecutorService;")
	)
	private static ThreadFactory neptunium$lowerIoPriority(ThreadFactory factory) {
		return task -> {
			Thread thread = factory.newThread(task);
			thread.setPriority(NEPTUNIUM$PRIORITY);
			return thread;
		};
	}
}
