package dev.neptunium.benchmark;

/** Parts of the render thread's work that are measured separately for every frame. */
public enum Stage {
	/** Everything the server sent, including applying the blocks of new chunks. */
	PACKETS,
	/** The part of {@link #PACKETS} that is spent on applying chunks. */
	CHUNK_DATA,
	TICK,
	/** Handing the light of new chunks to the light engine. */
	LIGHT_QUEUE,
	LIGHT_ENGINE,
	/** Finding visible chunks, starting mesh tasks and uploading finished meshes. */
	TERRAIN;

	private long started;
	private long nanos;

	public void begin() {
		this.started = System.nanoTime();
	}

	public void end() {
		this.nanos += System.nanoTime() - this.started;
	}

	long take() {
		long result = this.nanos;
		this.nanos = 0L;
		return result;
	}
}
