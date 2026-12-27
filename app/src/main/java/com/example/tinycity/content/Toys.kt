package com.example.tinycity.content

import android.graphics.Bitmap
import com.example.tinycity.domain.BuildingKind
import com.example.tinycity.domain.Need
import com.example.tinycity.domain.Tree
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.Resource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3

/**
 * The shapes and materials that everything on the island shares, made once at the start.
 * Close it last, after everything that uses it.
 */
class Toys {
    private val kept = mutableListOf<Resource>()

    /** Otherwise the SDK closes a resource together with the last thing that uses it. */
    private fun <T : Resource> keep(resource: T): T = resource.also {
        it.toGlobal()
        kept += it
    }

    /** One block of pixels for each colour, in a single row. */
    private val palette = keep(
        TextureResource.create(
            Bitmap.createBitmap(Paint.entries.size * BLOCK, BLOCK, Bitmap.Config.ARGB_8888).apply {
                Paint.entries.forEachIndexed { i, paint ->
                    val colour = android.graphics.Color.rgb(paint.red, paint.green, paint.blue)
                    for (x in 0 until BLOCK) for (y in 0 until BLOCK) setPixel(i * BLOCK + x, y, colour)
                }
            }
        )
    )
    private val matte = keep(matte(1f, 1f, 1f).apply { setBaseColorTexture(palette) })
    private val unlit = keep(UnlitMaterial.create().apply { setBaseColorTexture(palette) })
    private val glass = keep(flat(0.45f, 0.70f, 0.85f))

    private val buildings = BuildingKind.entries.associateWith { mesh(ToyShapes.building(it)) }
    private val windows = BuildingKind.entries.mapNotNull { kind -> ToyShapes.windows(kind)?.let { kind to mesh(it) } }.toMap()
    private val room = mesh(ToyShapes.room())
    private val lid = mesh(ToyShapes.lid())
    private val people = SHIRTS.map { mesh(ToyShapes.person(it)) }
    private val wishes = Need.entries.associateWith { mesh(ToyShapes.wish(it)) }
    private val trees = List(Tree.MAX_FRUIT + 1) { mesh(ToyShapes.tree(it)) }

    fun building(kind: BuildingKind): Entity = Entity().apply {
        addChild(ModelEntity(buildings.getValue(kind), matte))
        windows[kind]?.let { addChild(ModelEntity(it, glass)) }
    }

    /** A full house without its lid. */
    fun room(): Entity = ModelEntity(room, matte)

    fun addLidTo(entity: Entity) {
        entity.addChild(ModelEntity(lid, matte))
        entity.addChild(ModelEntity(windows.getValue(BuildingKind.HOUSE), glass))
    }

    /** Couples wear the same colour. */
    fun person(couple: Int): Entity = ModelEntity(people[couple % people.size], matte)

    /** Always bright, so it can be read at night. */
    fun wish(need: Need): Entity = ModelEntity(wishes.getValue(need), unlit)

    /** The same tree with 0, 1, 2 and more apples. Show one at a time. */
    fun trees(): List<Entity> = trees.map { ModelEntity(it, matte) }

    fun solid(shape: ToyShape): Entity = ModelEntity(mesh(shape), matte)

    /** Always bright, whatever the light. */
    fun bright(shape: ToyShape): Entity = ModelEntity(mesh(shape), unlit)

    /** The windows of all buildings: blue glass by [day], dark at night, and amber as far as they are [lit] from inside. */
    fun showWindows(day: Float, lit: Float) {
        if (day == lastDay && lit == lastLit) return
        lastDay = day
        lastLit = lit
        fun mix(glassByDay: Float, glassAtNight: Float, lamp: Float): Float {
            val unlit = glassAtNight + (glassByDay - glassAtNight) * day
            return unlit + (lamp - unlit) * lit
        }
        glass.setBaseColor(Color4(mix(0.45f, 0.07f, 1f), mix(0.70f, 0.10f, 0.68f), mix(0.85f, 0.16f, 0.15f), 1f))
    }

    private var lastDay = 1f
    private var lastLit = 0f

    private fun mesh(shape: ToyShape): MeshResource {
        fun vectors(numbers: List<Float>) = numbers.chunked(3) { (x, y, z) -> Vector3(x, y, z) }
        val at = vectors(shape.positions)
        val low = Vector3(at.minOf { it.x }, at.minOf { it.y }, at.minOf { it.z })
        val high = Vector3(at.maxOf { it.x }, at.maxOf { it.y }, at.maxOf { it.z })
        return keep(
            MeshResource.createWithMeshModel(
                MeshModel(
                    positions = at,
                    triangleIndices = shape.triangles,
                    normals = vectors(shape.normals),
                    uv0 = shape.paints.map { Vector2((it.ordinal + 0.5f) / Paint.entries.size, 0.5f) },
                ),
                BoundingBox(
                    center = Vector3((low.x + high.x) / 2f, (low.y + high.y) / 2f, (low.z + high.z) / 2f),
                    halfExtent = Vector3((high.x - low.x) / 2f, (high.y - low.y) / 2f, (high.z - low.z) / 2f),
                ),
                "toy${kept.size}",
            )
        )
    }

    fun close() = kept.asReversed().forEach { it.close() }

    private companion object {
        const val BLOCK = 8
        val SHIRTS = listOf(Paint.SHIRT_RED, Paint.SHIRT_BLUE, Paint.SHIRT_YELLOW, Paint.SHIRT_PURPLE, Paint.SHIRT_WHITE)
    }
}
