package dev.neptunium.benchmark;

import jdk.jfr.Event;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/** Marks slow frames in Flight Recorder, so that the samples taken during them can be found. */
@Name("neptunium.SlowFrame")
@StackTrace(false)
final class SlowFrameEvent extends Event {
	private static final long THRESHOLD = 22_000_000L;

	String scene;
	long nanos;

	static void record(String scene, long nanos) {
		if (nanos > THRESHOLD) {
			SlowFrameEvent event = new SlowFrameEvent();
			event.scene = scene;
			event.nanos = nanos;
			event.commit();
		}
	}
}
