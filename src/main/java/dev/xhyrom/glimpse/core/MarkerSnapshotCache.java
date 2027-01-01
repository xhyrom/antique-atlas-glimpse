package dev.xhyrom.glimpse.core;

import folk.sisby.antique_atlas.MarkerTexture;

import java.util.Arrays;

public final class MarkerSnapshotCache {
	public interface Builder {
		void build(Snapshot snapshot);
	}

	public static final class Snapshot {
		public double[] x = new double[0];
		public double[] z = new double[0];
		public MarkerTexture[] textures = new MarkerTexture[0];
		public int[] accentRgb = new int[0];
		public boolean[] structure = new boolean[0];
		public int count;

		public void clear() {
			count = 0;
		}

		public void add(double x, double z, MarkerTexture texture, int accentRgb, boolean structure) {
			if (count == this.x.length) grow(Math.max(16, count * 2));
			this.x[count] = x;
			this.z[count] = z;
			this.textures[count] = texture;
			this.accentRgb[count] = accentRgb;
			this.structure[count] = structure;
			count++;
		}

		private void grow(int capacity) {
			int next = Math.max(capacity, Math.max(16, count * 2));
			x = Arrays.copyOf(x, next);
			z = Arrays.copyOf(z, next);
			textures = Arrays.copyOf(textures, next);
			accentRgb = Arrays.copyOf(accentRgb, next);
			structure = Arrays.copyOf(structure, next);
		}
	}

	private final long ttlNanos;
	private Object cachedAtlas;
	private final Snapshot waypoints = new Snapshot();
	private final Snapshot all = new Snapshot();
	private boolean waypointsBuilt;
	private boolean allBuilt;
	private long waypointsBuiltAt;
	private long allBuiltAt;

	public MarkerSnapshotCache(long ttlNanos) {
		this.ttlNanos = Math.max(0L, ttlNanos);
	}

	public Snapshot get(long nowNanos, Object atlas, boolean includeStructures, Builder builder) {
		if (atlas != cachedAtlas) {
			cachedAtlas = atlas;
			waypoints.clear();
			all.clear();
			waypointsBuilt = false;
			allBuilt = false;
		}
		Snapshot snapshot = includeStructures ? all : waypoints;
		boolean built = includeStructures ? allBuilt : waypointsBuilt;
		long builtAt = includeStructures ? allBuiltAt : waypointsBuiltAt;
		if (!built || nowNanos - builtAt >= ttlNanos) {
			snapshot.clear();
			builder.build(snapshot);
			if (includeStructures) {
				allBuilt = true;
				allBuiltAt = nowNanos;
			} else {
				waypointsBuilt = true;
				waypointsBuiltAt = nowNanos;
			}
		}
		return snapshot;
	}
}
