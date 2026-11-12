package slimeknights.neo.neoforge.client.model.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import org.joml.Vector3f;

/** Emulation of NeoForge's TransformingVertexPipeline: transforms positions and normals before forwarding. */
public class TransformingVertexPipeline implements VertexConsumer {
  private final VertexConsumer parent;
  private final Transformation transform;

  public TransformingVertexPipeline(VertexConsumer parent, Transformation transform) {
    this.parent = parent;
    this.transform = transform;
  }

  @Override
  public VertexConsumer addVertex(float x, float y, float z) {
    Vector3f v = new Vector3f(x, y, z);
    transform.getMatrix().transformPosition(v);
    parent.addVertex(v.x, v.y, v.z);
    return this;
  }

  @Override
  public VertexConsumer setNormal(float x, float y, float z) {
    Vector3f n = new Vector3f(x, y, z);
    transform.getMatrix().transformDirection(n);
    parent.setNormal(n.x, n.y, n.z);
    return this;
  }

  @Override public VertexConsumer setColor(int r, int g, int b, int a) { parent.setColor(r, g, b, a); return this; }
  @Override public VertexConsumer setColor(int color) { parent.setColor(color); return this; }
  @Override public VertexConsumer setUv(float u, float v) { parent.setUv(u, v); return this; }
  @Override public VertexConsumer setUv1(int u, int v) { parent.setUv1(u, v); return this; }
  @Override public VertexConsumer setUv2(int u, int v) { parent.setUv2(u, v); return this; }
  @Override public VertexConsumer setUv3(float u, float v) { parent.setUv3(u, v); return this; }
  @Override public VertexConsumer setLineWidth(float width) { parent.setLineWidth(width); return this; }
}
