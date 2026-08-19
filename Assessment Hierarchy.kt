import kotlin.test.*

/**
 * A `Hierarchy` stores an arbitrary _forest_ (an ordered collection of ordered trees)
 * as an array of node IDs in the order of DFS traversal, combined with a parallel array of node depths.
 *
 * Parent-child relationships are identified by the position in the array and the associated depth.
 * Each tree root has depth 0, its children have depth 1 and follow it in the array, their children have depth 2 and follow them, etc.
 *
 * Example:
 * ```
 * nodeIds: 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
 * depths:  0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2
 * ```
 *
 * the forest can be visualized as follows:
 * ```
 * 1
 * - 2
 * - - 3
 * - - - 4
 * - 5
 * 6
 * - 7
 * 8
 * - 9
 * - 10
 * - - 11
 * ```
 *
 * 1 is a parent of 2 and 5, 2 is a parent of 3, etc.
 *
 * Invariants on the depths array:
 *  * Depth of the first element is 0.
 *  * If the depth of a node is `D`, the depth of the next node in the array can be:
 *      * `D + 1` if the next node is a child of this node;
 *      * `D` if the next node is a sibling of this node;
 *      * `d < D` - in this case the next node is not related to this node.
 */
interface Hierarchy {
  val size: Int

  fun nodeId(index: Int): Int

  fun depth(index: Int): Int

  fun formatString(): String {
    return (0 until size).joinToString(
      separator = ", ",
      prefix = "[",
      postfix = "]"
    ) { i -> "${nodeId(i)}:${depth(i)}" }
  }
}

/**
 * A node is kept only if it and all of its parents pass the predicate.
 */
fun Hierarchy.filter(nodeIdPredicate: (Int) -> Boolean): Hierarchy {
  val nodeIds = IntArray(size)
  val depths = IntArray(size)

  var count = 0
  var skippedDepth: Int? = null

  for (i in 0 until size) {
    val depth = depth(i)

    // We're inside a subtree whose parent was filtered out.
    if (skippedDepth != null) {
      if (depth > skippedDepth) {
        continue
      }

      skippedDepth = null
    }

    val nodeId = nodeId(i)

    if (!nodeIdPredicate(nodeId)) {
      skippedDepth = depth
      continue
    }

    nodeIds[count] = nodeId
    depths[count] = depth
    count++
  }

  return ArrayBasedHierarchy(
    nodeIds.copyOf(count),
    depths.copyOf(count)
  )
}

class ArrayBasedHierarchy(
  private val myNodeIds: IntArray,
  private val myDepths: IntArray,
) : Hierarchy {

  override val size: Int
    get() = myNodeIds.size

  override fun nodeId(index: Int): Int = myNodeIds[index]

  override fun depth(index: Int): Int = myDepths[index]
}

class FilterTest {

  private fun assertHierarchyEquals(
    expectedNodeIds: IntArray,
    expectedDepths: IntArray,
    actual: Hierarchy,
  ) {
    val expected = ArrayBasedHierarchy(expectedNodeIds, expectedDepths)
    assertEquals(expected.formatString(), actual.formatString())
  }

  @Test
  fun testFilter() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
      intArrayOf(0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2)
    )

    val result = hierarchy.filter { it % 3 != 0 }

    assertHierarchyEquals(
      intArrayOf(1, 2, 5, 8, 10, 11),
      intArrayOf(0, 1, 1, 0, 1, 2),
      result
    )
  }

  @Test
  fun testEmptyHierarchy() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(),
      intArrayOf()
    )

    val result = hierarchy.filter { true }

    assertHierarchyEquals(
      intArrayOf(),
      intArrayOf(),
      result
    )
  }

  @Test
  fun testKeepsEverything() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4),
      intArrayOf(0, 1, 2, 0)
    )

    val result = hierarchy.filter { true }

    assertHierarchyEquals(
      intArrayOf(1, 2, 3, 4),
      intArrayOf(0, 1, 2, 0),
      result
    )
  }

  @Test
  fun testRemovingRootRemovesChildren() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4, 5),
      intArrayOf(0, 1, 2, 0, 1)
    )

    val result = hierarchy.filter { it != 1 }

    assertHierarchyEquals(
      intArrayOf(4, 5),
      intArrayOf(0, 1),
      result
    )
  }

  @Test
  fun testRemovingParentRemovesItsSubtree() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4, 5, 6),
      intArrayOf(0, 1, 2, 3, 1, 2)
    )

    val result = hierarchy.filter { it != 2 }

    assertHierarchyEquals(
      intArrayOf(1, 5, 6),
      intArrayOf(0, 1, 2),
      result
    )
  }

  @Test
  fun testRemovingLeafKeepsSibling() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4),
      intArrayOf(0, 1, 2, 2)
    )

    val result = hierarchy.filter { it != 3 }

    assertHierarchyEquals(
      intArrayOf(1, 2, 4),
      intArrayOf(0, 1, 2),
      result
    )
  }

  @Test
  fun testAllTreesCanBeRemoved() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4),
      intArrayOf(0, 1, 0, 1)
    )

    val result = hierarchy.filter { false }

    assertHierarchyEquals(
      intArrayOf(),
      intArrayOf(),
      result
    )
  }

  @Test
  fun testTreesAreFilteredSeparately() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(10, 11, 12, 20, 21, 22, 30),
      intArrayOf(0, 1, 1, 0, 1, 2, 0)
    )

    val result = hierarchy.filter { it != 11 && it != 21 }

    assertHierarchyEquals(
      intArrayOf(10, 12, 20, 30),
      intArrayOf(0, 1, 0, 0),
      result
    )
  }

  @Test
  fun testRejectedNodeDoesNotAffectNextSibling() {
    val hierarchy = ArrayBasedHierarchy(
      intArrayOf(1, 2, 3, 4, 5),
      intArrayOf(0, 1, 2, 1, 2)
    )

    val result = hierarchy.filter { it != 2 }

    assertHierarchyEquals(
      intArrayOf(1, 4, 5),
      intArrayOf(0, 1, 2),
      result
    )
  }
}