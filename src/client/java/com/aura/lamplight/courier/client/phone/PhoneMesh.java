package com.aura.lamplight.courier.client.phone;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class PhoneMesh {

	public static final float BODY_CENTER_Y = 0.228F;
	public static final float SCREEN_MIN_X = -0.1286F;
	public static final float SCREEN_MAX_X = 0.1286F;
	public static final float SCREEN_MIN_Y = 0.0077F;
	public static final float SCREEN_MAX_Y = 0.4483F;
	public static final float SCREEN_Z = 0.0093F;

	public record Vertex(float x, float y, float z, float nx, float ny, float nz) {
	}

	public record Triangle(Vertex a, Vertex b, Vertex c, String part, String material) {
	}

	private final List<Triangle> triangles;

	private PhoneMesh(List<Triangle> triangles) {
		this.triangles = triangles;
	}

	public List<Triangle> triangles() {
		return triangles;
	}

	public static PhoneMesh load(String resourcePath) {
		try (InputStream in = PhoneMesh.class.getResourceAsStream(resourcePath)) {
			return in == null ? new PhoneMesh(List.of()) : parse(in);
		} catch (IOException e) {
			return new PhoneMesh(List.of());
		}
	}

	private static PhoneMesh parse(InputStream in) throws IOException {
		List<float[]> pos = new ArrayList<>();
		List<float[]> nor = new ArrayList<>();
		List<Triangle> tris = new ArrayList<>();
		String part = "";
		String material = "";
		try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			String line;
			while ((line = r.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.charAt(0) == '#') {
					continue;
				}
				String[] p = line.split("\\s+");
				switch (p[0]) {
					case "o" -> part = p.length > 1 ? p[1] : "";
					case "usemtl" -> material = p.length > 1 ? p[1] : "";
					case "v" -> pos.add(new float[] { f(p[1]), f(p[2]), f(p[3]) });
					case "vn" -> nor.add(new float[] { f(p[1]), f(p[2]), f(p[3]) });
					case "f" -> {
						Vertex v0 = vertex(p[1], pos, nor);
						for (int i = 2; i + 1 < p.length; i++) {
							tris.add(new Triangle(v0, vertex(p[i], pos, nor), vertex(p[i + 1], pos, nor), part, material));
						}
					}
					default -> {
					}
				}
			}
		}
		return new PhoneMesh(List.copyOf(tris));
	}

	private static float f(String s) {
		return Float.parseFloat(s);
	}

	private static Vertex vertex(String token, List<float[]> pos, List<float[]> nor) {
		String[] parts = token.split("/");
		float[] p = pos.get(Integer.parseInt(parts[0]) - 1);
		float nx = 0, ny = 0, nz = 1;
		if (parts.length > 2 && !parts[2].isEmpty()) {
			float[] n = nor.get(Integer.parseInt(parts[2]) - 1);
			nx = n[0];
			ny = n[1];
			nz = n[2];
		}
		return new Vertex(p[0], p[1], p[2], nx, ny, nz);
	}
}
