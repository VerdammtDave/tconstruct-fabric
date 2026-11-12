package slimeknights.neo.neoforge.client.model.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Emulation of NeoForge's QuadBakingVertexConsumer: collects four vertices and bakes them into a vanilla quad. Per vertex colors are not part of 26.3 quads and are ignored. */
public class QuadBakingVertexConsumer implements VertexConsumer {
  private final Vector3f[] positions = new Vector3f[4];
  private final long[] uvs = new long[4];
  private int vertex = -1;
  private int tintIndex = -1;
  private boolean shade = true;
  private int lightEmission = 0;
  private Direction direction = Direction.UP;
  private TextureAtlasSprite sprite;
  private ChunkSectionLayer layer = ChunkSectionLayer.SOLID;
  private RenderType renderType;

  public void setTintIndex(int tintIndex) { this.tintIndex = tintIndex; }
  public void setShade(boolean shade) { this.shade = shade; }
  public void setAmbientOcclusion(boolean ao) {}
  public void setLightEmission(int light) { this.lightEmission = light; }
  public void setDirection(Direction direction) { this.direction = direction; }
  public void setSprite(TextureAtlasSprite sprite, ChunkSectionLayer layer, RenderType renderType) {
    this.sprite = sprite;
    this.layer = layer;
    this.renderType = renderType;
  }

  @Override
  public VertexConsumer addVertex(float x, float y, float z) {
    vertex++;
    if (vertex > 3) {
      throw new IllegalStateException("Too many vertices for one quad");
    }
    positions[vertex] = new Vector3f(x, y, z);
    return this;
  }

  @Override public VertexConsumer setUv(float u, float v) { uvs[vertex] = UVPair.pack(u, v); return this; }
  @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
  @Override public VertexConsumer setColor(int color) { return this; }
  @Override public VertexConsumer setUv1(int u, int v) { return this; }
  @Override public VertexConsumer setUv2(int u, int v) { return this; }
  @Override public VertexConsumer setUv3(float u, float v) { return this; }
  @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
  @Override public VertexConsumer setLineWidth(float width) { return this; }

  /** Builds the quad from the four vertices added since the last bake */
  public BakedQuad bakeQuad() {
    if (vertex != 3) {
      throw new IllegalStateException("Quad needs exactly four vertices, got " + (vertex + 1));
    }
    vertex = -1;
    BakedQuad.MaterialInfo info = new BakedQuad.MaterialInfo(sprite, layer, renderType, renderType, renderType, tintIndex, shade ? null : Direction.UP, lightEmission);
    return new BakedQuad(positions[0], positions[1], positions[2], positions[3], uvs[0], uvs[1], uvs[2], uvs[3], direction, info);
  }
}
